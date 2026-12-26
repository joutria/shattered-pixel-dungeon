package locks;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.AdviceAdapter;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

/**
 * Tells LockLog about every lock the game takes (synchronized methods and blocks), as its classes load.
 */
public class LockAgent {

	private static final String LOG = "locks/LockLog";
	private static final String TAKES_LOCK = "(Ljava/lang/Object;)V";

	public static void premain( String args, Instrumentation in ){
		in.addTransformer(new ClassFileTransformer() {
			@Override
			public byte[] transform( ClassLoader loader, String name, Class<?> redefined, ProtectionDomain domain, byte[] bytes ){
				if (name == null || !(name.startsWith("com/watabou") || name.startsWith("com/shatteredpixel"))) return null;
				try {
					ClassReader reader = new ClassReader(bytes);
					ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
					reader.accept(new Locks(writer, name), ClassReader.EXPAND_FRAMES);
					return writer.toByteArray();
				} catch (Throwable t){
					System.err.println("locks: " + name + " is not watched: " + t);
					return null;
				}
			}
		});
	}

	private static class Locks extends ClassVisitor {
		final String owner;

		Locks( ClassVisitor next, String owner ){
			super(Opcodes.ASM9, next);
			this.owner = owner;
		}

		@Override
		public MethodVisitor visitMethod( int access, String name, String desc, String signature, String[] exceptions ){
			MethodVisitor next = super.visitMethod(access, name, desc, signature, exceptions);
			boolean isSynchronized = (access & Opcodes.ACC_SYNCHRONIZED) != 0;
			boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;

			return new AdviceAdapter(Opcodes.ASM9, next, access, name, desc) {
				//a synchronized method holds its object, or its class if it is static
				private void methodLock( String call ){
					if (isStatic) super.visitLdcInsn(Type.getObjectType(owner));
					else super.visitVarInsn(ALOAD, 0);
					super.visitMethodInsn(INVOKESTATIC, LOG, call, TAKES_LOCK, false);
				}

				@Override
				protected void onMethodEnter(){
					if (isSynchronized) methodLock("in");
				}

				@Override
				protected void onMethodExit( int opcode ){
					if (isSynchronized) methodLock("out");
				}

				@Override
				public void visitInsn( int opcode ){
					if (opcode == MONITORENTER || opcode == MONITOREXIT){
						super.visitInsn(DUP);
						super.visitMethodInsn(INVOKESTATIC, LOG, opcode == MONITORENTER ? "in" : "out", TAKES_LOCK, false);
					}
					super.visitInsn(opcode);
				}
			};
		}
	}
}
