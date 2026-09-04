package me.shingas.chatSystem.data;

import org.bukkit.Material;

public record GradientData(
        String id,
        String name,
        Material item,
        String gradientStart,
        String gradientEnd,
        String permission
) {}
