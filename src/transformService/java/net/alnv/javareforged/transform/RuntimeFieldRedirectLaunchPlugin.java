package net.alnv.javareforged.transform;

import cpw.mods.modlauncher.serviceapi.ILaunchPluginService;
import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RuntimeFieldRedirectLaunchPlugin implements ILaunchPluginService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RuntimeFieldRedirectLaunchPlugin.class);
    private static final String ACCESS_OWNER = "net/alnv/javareforged/LocalPLayerAPI/context/ClientRuntimeStateAccess";
    private static final String MINECRAFT_OWNER = "net/minecraft/client/Minecraft";
    private static final String GAME_RENDERER_OWNER = "net/minecraft/client/renderer/GameRenderer";
    private static final AtomicBoolean FIRST_REWRITE_LOGGED = new AtomicBoolean();
    private static final AtomicInteger REWRITTEN_CLASS_COUNT = new AtomicInteger();
    private static final AtomicInteger REWRITTEN_FIELD_READ_COUNT = new AtomicInteger();

    private static final Map<FieldKey, String> GETFIELD_REDIRECTS = Map.ofEntries(
        Map.entry(new FieldKey("cameraEntity", "Lnet/minecraft/world/entity/Entity;"), "cameraEntity"),
        Map.entry(new FieldKey("crosshairPickEntity", "Lnet/minecraft/world/entity/Entity;"), "crosshairPickEntity"),
        Map.entry(new FieldKey("gameMode", "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;"), "gameMode"),
        Map.entry(new FieldKey("gameRenderer", "Lnet/minecraft/client/renderer/GameRenderer;"), "gameRenderer"),
        Map.entry(new FieldKey("gui", "Lnet/minecraft/client/gui/Gui;"), "gui"),
        Map.entry(new FieldKey("hitResult", "Lnet/minecraft/world/phys/HitResult;"), "hitResult"),
        Map.entry(new FieldKey("level", "Lnet/minecraft/client/multiplayer/ClientLevel;"), "level"),
        Map.entry(new FieldKey("levelRenderer", "Lnet/minecraft/client/renderer/LevelRenderer;"), "levelRenderer"),
        Map.entry(new FieldKey("particleEngine", "Lnet/minecraft/client/particle/ParticleEngine;"), "particleEngine"),
        Map.entry(new FieldKey("player", "Lnet/minecraft/client/player/LocalPlayer;"), "player"),
        Map.entry(new FieldKey("screen", "Lnet/minecraft/client/gui/screens/Screen;"), "screen"),
        Map.entry(new FieldKey("toast", "Lnet/minecraft/client/gui/components/toasts/ToastComponent;"), "toast")
    );
    private static final Map<FieldKey, String> GAME_RENDERER_GETFIELD_REDIRECTS = Map.ofEntries(
        Map.entry(new FieldKey("itemInHandRenderer", "Lnet/minecraft/client/renderer/ItemInHandRenderer;"), "itemInHandRenderer"),
        Map.entry(new FieldKey("mainCamera", "Lnet/minecraft/client/Camera;"), "mainCamera")
    );

    @Override
    public String name() {
        return "tsw_runtime_field_redirects";
    }

    @Override
    public EnumSet<Phase> handlesClass(Type classType, boolean isEmpty) {
        return handlesClass(classType, isEmpty, "classloading");
    }

    @Override
    public EnumSet<Phase> handlesClass(Type classType, boolean isEmpty, String reason) {
        if (isEmpty || !isTransformCandidate(classType.getClassName())) {
            return EnumSet.noneOf(Phase.class);
        }
        return EnumSet.of(Phase.AFTER);
    }

    @Override
    public int processClassWithFlags(Phase phase, ClassNode classNode, Type classType, String reason) {
        if (phase != Phase.AFTER || !isTransformCandidate(classType.getClassName())) {
            return ComputeFlags.NO_REWRITE;
        }

        int redirectedReads = 0;
        for (MethodNode method : classNode.methods) {
            redirectedReads += rewriteRuntimeFieldReads(method);
        }

        if (redirectedReads > 0) {
            logRewrite(classType.getClassName(), redirectedReads, reason);
            return ComputeFlags.SIMPLE_REWRITE;
        }

        return ComputeFlags.NO_REWRITE;
    }

    private static int rewriteRuntimeFieldReads(MethodNode method) {
        if (shouldSkipMethod(method)) {
            return 0;
        }

        int redirectedReads = 0;

        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
            AbstractInsnNode nextInsn = insn.getNext();
            if (!(insn instanceof FieldInsnNode fieldInsn)) {
                insn = nextInsn;
                continue;
            }
            if (fieldInsn.getOpcode() != Opcodes.GETFIELD) {
                insn = nextInsn;
                continue;
            }

            String accessorName;
            String ownerDescriptor;
            if (MINECRAFT_OWNER.equals(fieldInsn.owner)) {
                accessorName = GETFIELD_REDIRECTS.get(new FieldKey(fieldInsn.name, fieldInsn.desc));
                ownerDescriptor = "Lnet/minecraft/client/Minecraft;";
            } else if (GAME_RENDERER_OWNER.equals(fieldInsn.owner)) {
                accessorName = GAME_RENDERER_GETFIELD_REDIRECTS.get(new FieldKey(fieldInsn.name, fieldInsn.desc));
                ownerDescriptor = "Lnet/minecraft/client/renderer/GameRenderer;";
            } else {
                insn = nextInsn;
                continue;
            }

            if (accessorName == null) {
                insn = nextInsn;
                continue;
            }

            method.instructions.set(
                fieldInsn,
                new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    ACCESS_OWNER,
                    accessorName,
                    "(" + ownerDescriptor + ")" + fieldInsn.desc,
                    false
                )
            );
            redirectedReads++;
            insn = nextInsn;
        }

        return redirectedReads;
    }

    private static boolean shouldSkipMethod(MethodNode method) {
        return method.name.startsWith("tsw$")
            || method.name.startsWith("handler$")
            || method.name.startsWith("redirect$")
            || method.name.contains("$javareforged$")
            || "<init>".equals(method.name)
            || "<clinit>".equals(method.name);
    }

    private static boolean isTransformCandidate(String className) {
        return className.startsWith("net.minecraft.client.")
            || className.startsWith("net.neoforged.neoforge.")
            || className.startsWith("com.mojang.blaze3d.");
    }

    private record FieldKey(String name, String desc) {
    }

    private static void logRewrite(String className, int redirectedReads, String reason) {
        int classCount = REWRITTEN_CLASS_COUNT.incrementAndGet();
        int fieldReadCount = REWRITTEN_FIELD_READ_COUNT.addAndGet(redirectedReads);

        if (FIRST_REWRITE_LOGGED.compareAndSet(false, true)) {
            LOGGER.info(
                "TSW runtime field redirect launch plugin rewrote first class: {} ({} field reads, reason={}, totals: {} classes / {} field reads)",
                className,
                redirectedReads,
                reason,
                classCount,
                fieldReadCount
            );
            return;
        }

        LOGGER.debug(
            "TSW runtime field redirect launch plugin rewrote class: {} ({} field reads, reason={}, totals: {} classes / {} field reads)",
            className,
            redirectedReads,
            reason,
            classCount,
            fieldReadCount
        );
    }
}
