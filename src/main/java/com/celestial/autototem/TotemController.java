package com.celestial.autototem;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.sync.ItemStackHash;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

/** Lógica del AutoTotem. Solo usa el clic de inventario normal del juego. */
public final class TotemController {
    public enum State {
        DISABLED("Desactivado"),
        EQUIPPED("Equipado"),
        CONFIRMING("Confirmando..."),
        WAITING("Esperando retraso"),
        NO_TOTEMS("Sin tótems"),
        OFFHAND_BUSY("2ª mano ocupada"),
        MAIN_HAND_ONLY("Tótem en mano principal"),
        SCREEN_OPEN("Contenedor abierto"),
        IDLE("En espera");

        public final String label;

        State(String label) {
            this.label = label;
        }
    }

    /** Botón que el protocolo usa para "intercambiar con la segunda mano". */
    private static final int OFFHAND_BUTTON = 40;
    private static final int MAIN_SIZE = 36;
    private static final int HOTBAR_SIZE = 9;
    /** Espera mínima antes de repetir una acción que el servidor no confirmó. */
    private static final long RETRY_MS = 250;
    /** Si la confirmación nunca llega, se vuelve a intentar pasado este tiempo. */
    private static final long CONFIRM_TIMEOUT_MS = 5000;

    private final Config config;
    private State state = State.IDLE;
    private int totemCount;
    private int previousCount = -1;
    private long needSince = -1;
    private long lastAction = -1;
    private boolean warnedNoTotems;
    /** Hay un equipamiento que el servidor todavía no confirmó. */
    private boolean pending;
    private int countAtSwap = -1;
    private boolean announced;

    public TotemController(Config config) {
        this.config = config;
    }

    /** El servidor envió el inventario completo del jugador. */
    public void onServerInventory() {
        pending = false;
    }

    public State state() {
        return state;
    }

    public int totemCount() {
        return totemCount;
    }

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null || !player.isAlive() || player.isSpectator()) {
            previousCount = -1;
            needSince = -1;
            lastAction = -1;
            warnedNoTotems = false;
            pending = false;
            countAtSwap = -1;
            totemCount = 0;
            state = config.enabled ? State.IDLE : State.DISABLED;
            return;
        }

        PlayerInventory inventory = player.getInventory();
        totemCount = count(player, inventory);
        boolean cursorTotem = isTotem(player.currentScreenHandler.getCursorStack());
        if (previousCount >= 0 && totemCount > previousCount && !cursorTotem) {
            warnedNoTotems = false;
            notify(player, "Nuevo tótem detectado (" + totemCount + ")");
        }
        previousCount = totemCount;

        long now = System.nanoTime() / 1_000_000L;
        // Se gastó un tótem: el siguiente no espera a la acción anterior.
        if (countAtSwap >= 0 && totemCount < countAtSwap) {
            countAtSwap = -1;
            pending = false;
            lastAction = -1;
        }
        if (pending && now - lastAction > CONFIRM_TIMEOUT_MS) {
            pending = false;
        }

        if (!config.enabled) {
            waitAs(State.DISABLED);
            return;
        }
        ItemStack offhand = player.getOffHandStack();
        if (isTotem(offhand)) {
            warnedNoTotems = false;
            waitAs(pending ? State.CONFIRMING : State.EQUIPPED);
            if (!pending && countAtSwap >= 0) {
                announceConfirmed(player);
            }
            return;
        }
        if (pending) {
            waitAs(State.CONFIRMING);
            return;
        }
        if (!offhand.isEmpty() && config.offhandProtection) {
            waitAs(State.OFFHAND_BUSY);
            return;
        }

        int source = findTotem(inventory);
        if (source < 0) {
            boolean inMain = isTotem(player.getMainHandStack());
            waitAs(inMain ? State.MAIN_HAND_ONLY : State.NO_TOTEMS);
            if (!inMain && totemCount == 0 && !warnedNoTotems) {
                warnedNoTotems = true;
                notify(player, "No quedan tótems");
            }
            return;
        }
        // Con un cofre u otro contenedor abierto no se toca el inventario.
        if (player.currentScreenHandler != player.playerScreenHandler || !player.currentScreenHandler.getCursorStack().isEmpty()) {
            waitAs(State.SCREEN_OPEN);
            return;
        }

        if (needSince < 0) {
            needSince = now;
        }
        long delay = config.effectiveDelayMs();
        if (now - needSince < delay || (lastAction >= 0 && now - lastAction < Math.max(delay, config.antiGhost ? RETRY_MS : retryMs(client, player)))) {
            state = State.WAITING;
            return;
        }

        // Los espacios 0-8 (barra rápida) son 36-44 en el contenedor del jugador.
        int slotId = source < HOTBAR_SIZE ? MAIN_SIZE + source : source;
        client.interactionManager.clickSlot(player.playerScreenHandler.syncId, slotId, OFFHAND_BUTTON, SlotActionType.SWAP, player);
        if (config.antiGhost) {
            requestResync(client, player.playerScreenHandler);
            pending = true;
        }
        countAtSwap = totemCount;
        announced = false;
        lastAction = now;
        needSince = -1;
        state = pending ? State.CONFIRMING : State.WAITING;
        if (!pending && isTotem(player.getOffHandStack())) {
            notify(player, "Tótem equipado");
        }
    }

    /** Avisa una sola vez cuando el servidor confirma (countAtSwap sigue sirviendo para detectar el gasto). */
    private void announceConfirmed(ClientPlayerEntity player) {
        if (config.antiGhost && !announced) {
            announced = true;
            notify(player, "Tótem equipado");
        }
    }

    /**
     * Pide al servidor el inventario real: un clic fuera de la ventana, con el cursor
     * vacío y una revisión atrasada, no mueve nada y hace que reenvíe todo.
     */
    private static void requestResync(MinecraftClient client, ScreenHandler handler) {
        if (client.getNetworkHandler() == null) {
            return;
        }
        client.getNetworkHandler().sendPacket(new ClickSlotC2SPacket(handler.syncId, handler.getRevision() - 1,
                (short) -999, (byte) 0, SlotActionType.PICKUP, Int2ObjectMaps.emptyMap(), ItemStackHash.EMPTY));
    }

    /** Con ping alto se espera la respuesta del servidor antes de reintentar. */
    private static long retryMs(MinecraftClient client, ClientPlayerEntity player) {
        if (client.getNetworkHandler() == null) {
            return RETRY_MS;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(player.getUuid());
        int ping = entry == null ? 0 : entry.getLatency();
        return Math.max(RETRY_MS, Math.min(ping + 100L, 1500L));
    }

    private void waitAs(State newState) {
        state = newState;
        needSince = -1;
    }

    /** Nunca elige la ranura seleccionada: lo de la mano principal no se mueve. */
    private int findTotem(PlayerInventory inventory) {
        int limit = config.inventoryDetection ? MAIN_SIZE : HOTBAR_SIZE;
        int selected = inventory.getSelectedSlot();
        // Primero el inventario principal, para conservar la barra rápida.
        for (int i = HOTBAR_SIZE; i < limit; i++) {
            if (isTotem(inventory.getStack(i))) {
                return i;
            }
        }
        for (int i = 0; i < HOTBAR_SIZE; i++) {
            if (i != selected && isTotem(inventory.getStack(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int count(ClientPlayerEntity player, PlayerInventory inventory) {
        int total = 0;
        for (int i = 0; i < MAIN_SIZE; i++) {
            ItemStack stack = inventory.getStack(i);
            if (isTotem(stack)) {
                total += stack.getCount();
            }
        }
        ItemStack offhand = player.getOffHandStack();
        return isTotem(offhand) ? total + offhand.getCount() : total;
    }

    private static boolean isTotem(ItemStack stack) {
        return stack.isOf(Items.TOTEM_OF_UNDYING);
    }

    private void notify(ClientPlayerEntity player, String message) {
        if (config.notifications && config.enabled) {
            player.sendMessage(Text.literal("§bCelestial §7» §f" + message), true);
        }
    }
}
