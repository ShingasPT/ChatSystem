package me.shingas.chatSystem.data;

public enum ChatPerm {

    BASE("chatsystem.nick"),
    RESET("chatsystem.nick.reset"),

    WHITE_CHAT("chatsystem.chat.white"),
    CHAT_BYPASS("chatsystem.chat.bypass"),

    COLOR("chatsystem.nick.color"),
    COLOR_SPECIFIC("chatsystem.nick.color.%s"),

    FORMAT("chatsystem.nick.format"),
    FORMAT_SPECIFIC("chatsystem.nick.format.%s"),

    GRADIENT("chatsystem.nick.gradient"),
    GRADIENTS("chatsystem.nick.gradients"),
    GRADIENT_PRESET("chatsystem.nick.gradients.%s"),

    ADMIN("chatsystem.nick.admin");

    private final String node;

    ChatPerm(String node) {
        this.node = node;
    }

    public String node() {
        return node;
    }

    public String of(String value) {
        return node.replace("%s", value);
    }
}
