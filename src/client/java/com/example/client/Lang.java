package com.example.client;
final class Lang {
  static String tr(String s) {
    String key = "legacy_crosshair_engine.ui." + Integer.toHexString(s.hashCode());
    return net.minecraft.locale.Language.getInstance().getOrDefault(key, s);
  }
}
