package dev.orikami.cirrus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * SmartTube is compiled with older versions of some libraries than those of the APK (cirrus.gradle). This reads all the code of
 * the app and checks that each method and each field that it asks from them is still there: a missing one would crash on the TV.
 */
public class LibraryLinksTest {
    private static final String[] LIBRARIES = {
            "okhttp3/", "okio/", "com/google/gson/", "com/google/protobuf/", "org/chromium/net/"};
    private final Map<String, Type> mTypes = new HashMap<>();
    private final Set<String> mMissing = new TreeSet<>();
    private int mChecked;

    @Test
    public void everyCallFindsItsMethod() throws Exception {
        List<byte[]> classes = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            readClasses(new File(entry), classes);
        }

        for (byte[] bytes : classes) {
            new ClassReader(bytes).accept(new Links(), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }

        assertTrue("calls: " + mChecked, mChecked > 1000);
        assertEquals("", String.join("\n", mMissing));
    }

    private void readClasses(File entry, List<byte[]> result) throws IOException {
        if (entry.isDirectory()) {
            Files.walkFileTree(entry.toPath(), new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    if (file.toString().endsWith(".class")) {
                        result.add(Files.readAllBytes(file));
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } else if (entry.getName().endsWith(".jar") && entry.exists()) {
            try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(entry.toPath()))) {
                for (ZipEntry item = zip.getNextEntry(); item != null; item = zip.getNextEntry()) {
                    if (item.getName().endsWith(".class") && !item.getName().startsWith("META-INF/")
                            && !item.getName().endsWith("module-info.class")) {
                        result.add(zip.readAllBytes());
                    }
                }
            }
        }
    }

    private static boolean isInLibraries(String name) {
        for (String library : LIBRARIES) {
            if (name.startsWith(library)) {
                return true;
            }
        }
        return false;
    }

    private Type findType(String name) {
        if (!mTypes.containsKey(name)) {
            Type type = null;
            try (InputStream stream = getClass().getClassLoader().getResourceAsStream(name + ".class")) {
                if (stream != null) {
                    type = new Type();
                    new ClassReader(stream).accept(type, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                }
            } catch (IOException e) {
                throw new IllegalStateException(name, e);
            }
            mTypes.put(name, type);
        }
        return mTypes.get(name);
    }

    private boolean hasMember(String owner, String member) {
        Type type = findType(owner);
        if (type == null) {
            return false;
        }
        if (type.members.contains(member)) {
            return true;
        }
        for (String parent : type.parents) {
            if (hasMember(parent, member)) {
                return true;
            }
        }
        return false;
    }

    /** What a class offers. */
    private static final class Type extends ClassVisitor {
        final Set<String> members = new HashSet<>();
        final List<String> parents = new ArrayList<>();

        Type() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            if (superName != null) {
                parents.add(superName);
            }
            parents.addAll(List.of(interfaces));
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            members.add(name + descriptor);
            return null;
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            members.add(name + ":" + descriptor);
            return null;
        }
    }

    /** What a class asks for. */
    private final class Links extends ClassVisitor {
        private String mName;

        Links() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            mName = name;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public void visitMethodInsn(int opcode, String owner, String method, String type, boolean isInterface) {
                    check(owner, method + type);
                }

                @Override
                public void visitFieldInsn(int opcode, String owner, String field, String type) {
                    check(owner, field + ":" + type);
                }

                @Override
                public void visitInvokeDynamicInsn(String method, String type, Handle bootstrap, Object... arguments) {
                    for (Object argument : arguments) {
                        if (argument instanceof Handle) { // Class::method
                            check(((Handle) argument).getOwner(), ((Handle) argument).getName() + ((Handle) argument).getDesc());
                        }
                    }
                }
            };
        }

        private void check(String owner, String member) {
            if (isInLibraries(owner)) {
                mChecked++;
                if (!hasMember(owner, member)) {
                    mMissing.add(mName + " -> " + owner + "." + member);
                }
            }
        }
    }
}
