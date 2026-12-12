package me.ichiban.itemshowcase.chat;

public enum ChatTag {
    ITEM("item"), OFFHAND("offhand"), INVENTORY("inventory"), ENDER_CHEST("enderchest");

    private final String key;

    ChatTag(String key) {
        this.key = key;
    }

    public String getKey() { return key; }

    public String getPermission() { return "itemshowcase.use." + key; }

    public boolean singleItem() {
        return this == ITEM || this == OFFHAND;
    }
}
