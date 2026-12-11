package com.sovereign.override.defense;

import java.util.List;
import java.util.Optional;

/**
 * High-speed Java 17 StackWalker utility to pinpoint which external horror mod class
 * attempted a hostile or anti-cheat call against a Sovereign-protected player.
 */
public final class CallerInspector {
    private static final StackWalker WALKER = StackWalker.getInstance();

    private static final List<String> IGNORED_PREFIXES = List.of(
            "java.",
            "javax.",
            "jdk.",
            "sun.",
            "com.sun.",
            "org.spongepowered.",
            "cpw.mods.",
            "net.minecraftforge.",
            "net.fabricmc.",
            "net.minecraft.",
            "com.mojang.",
            "com.sovereign.override.mixin.",
            "com.sovereign.override.defense.",
            "com.sovereign.override.core."
    );

    private CallerInspector() {}

    public record CallerOrigin(String className, String simpleName, String methodName, String inferredPackage) {
        public String displayTag() {
            return simpleName + "." + methodName + "()";
        }
    }

    public static CallerOrigin identifyExternalCaller() {
        Optional<StackWalker.StackFrame> external = WALKER.walk(stream ->
                stream.filter(frame -> !isFrameworkClass(frame.getClassName()))
                        .findFirst()
        );

        if (external.isPresent()) {
            StackWalker.StackFrame frame = external.get();
            String cls = frame.getClassName();
            int lastDot = cls.lastIndexOf('.');
            String simple = lastDot >= 0 ? cls.substring(lastDot + 1) : cls;
            String pkg = extractRootPackage(cls);
            return new CallerOrigin(cls, simple, frame.getMethodName(), pkg);
        }

        // Fallback: identify first non-Sovereign Minecraft frame if triggered directly by vanilla/command
        Optional<StackWalker.StackFrame> mcFrame = WALKER.walk(stream ->
                stream.filter(frame -> !frame.getClassName().startsWith("com.sovereign.override."))
                        .filter(frame -> !frame.getClassName().startsWith("java."))
                        .filter(frame -> !frame.getClassName().startsWith("org.spongepowered."))
                        .findFirst()
        );
        if (mcFrame.isPresent()) {
            StackWalker.StackFrame frame = mcFrame.get();
            String cls = frame.getClassName();
            int lastDot = cls.lastIndexOf('.');
            String simple = lastDot >= 0 ? cls.substring(lastDot + 1) : cls;
            return new CallerOrigin(cls, simple, frame.getMethodName(), "minecraft");
        }
        return new CallerOrigin("unknown", "UnknownSource", "invoke", "unknown");
    }

    private static boolean isFrameworkClass(String className) {
        for (String prefix : IGNORED_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static String extractRootPackage(String className) {
        String[] parts = className.split("\\.");
        if (parts.length >= 3) {
            return parts[0] + "." + parts[1] + "." + parts[2];
        }
        if (parts.length == 2) {
            return parts[0] + "." + parts[1];
        }
        return className;
    }
}
