package locks;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers in which order each thread takes locks. Two threads that take the same two locks in opposite orders
 * will one day wait for each other forever: it is told as a CYCLE, even if this time nothing froze.
 */
public class LockLog {

	private static final int MAX_PAIRS = 400000;
	private static final int STACK_LINES = 16;

	//the locks this thread has now, the first one taken first
	private static final ThreadLocal<ArrayList<Object>> held = ThreadLocal.withInitial(ArrayList::new);
	//first lock and second lock -> thread -> where it took them in that order
	private static final ConcurrentHashMap<Long, Map<String, String>> pairs = new ConcurrentHashMap<>();
	private static final Set<String> told = ConcurrentHashMap.newKeySet();

	public static void in( Object lock ){
		ArrayList<Object> mine = held.get();
		if (!has(mine, lock) && !mine.isEmpty()){
			String thread = Thread.currentThread().getName();
			String where = null;
			for (Object first : mine){
				Map<String, String> threads = pairs.computeIfAbsent(pair(first, lock), k -> new ConcurrentHashMap<>());
				if (!threads.containsKey(thread)){
					if (where == null) where = where();
					threads.put(thread, where);
					if (pairs.size() > MAX_PAIRS) pairs.clear();
				}
				Map<String, String> opposite = pairs.get(pair(lock, first));
				if (opposite == null) continue;
				for (Map.Entry<String, String> other : opposite.entrySet()){
					if (!other.getKey().equals(thread)) tell(thread, first, lock, threads.get(thread), other);
				}
			}
		}
		mine.add(lock);
	}

	public static void out( Object lock ){
		ArrayList<Object> mine = held.get();
		for (int i = mine.size() - 1; i >= 0; i--){
			if (mine.get(i) == lock){
				mine.remove(i);
				return;
			}
		}
	}

	private static void tell( String thread, Object first, Object second, String where, Map.Entry<String, String> other ){
		String order = name(first) + " -> " + name(second);
		if (told.contains(name(second) + " -> " + name(first)) || !told.add(order)) return;
		System.out.println("CYCLE " + thread + " holds " + name(first) + " and wants " + name(second) + where
				+ "\n   while " + other.getKey() + " holds " + name(second) + " and wants " + name(first) + other.getValue()
				+ "\nEND CYCLE");
		System.out.flush();
	}

	//by identity: some of the game's lists and points are equal without being the same lock
	private static boolean has( ArrayList<Object> locks, Object lock ){
		for (Object l : locks) if (l == lock) return true;
		return false;
	}

	private static long pair( Object first, Object second ){
		return ((long) System.identityHashCode(first) << 32) | (System.identityHashCode(second) & 0xffffffffL);
	}

	private static String name( Object lock ){
		return lock instanceof Class ? "class " + ((Class<?>) lock).getSimpleName() : shortName(lock.getClass().getName());
	}

	private static String shortName( String className ){
		return className.substring(className.lastIndexOf('.') + 1);
	}

	private static String where(){
		StackTraceElement[] stack = new Throwable().getStackTrace();
		StringBuilder text = new StringBuilder();
		//the first two are this class
		for (int i = 2; i < stack.length && i < 2 + STACK_LINES; i++){
			text.append("\n      ").append(shortName(stack[i].getClassName())).append('.').append(stack[i].getMethodName()).append(':').append(stack[i].getLineNumber());
		}
		return text.toString();
	}
}
