package com.xyazh.kanake.block.blocks.manaconnector;

/**
 * The two roles of a mana connector.
 *
 * <p>A transmitter extracts mana from the storage it is attached to and pushes
 * it to connected receivers. A receiver accepts mana and inserts it into its
 * own attached storage. Only one transmitter + one receiver may be paired, so
 * every link has exactly one direction.</p>
 */
public enum ManaConnectorType {
    RECEIVER("mana_connector.type.receiver"),
    TRANSMITTER("mana_connector.type.transmitter");

    private final String translationKey;

    ManaConnectorType(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }

    public boolean isReceiver() {
        return this == RECEIVER;
    }

    public boolean isTransmitter() {
        return this == TRANSMITTER;
    }
}
