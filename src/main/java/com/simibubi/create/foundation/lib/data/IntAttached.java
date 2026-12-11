package com.simibubi.create.foundation.lib.data;

/**
 * White-room replacement for Catnip's IntAttached: a value with a mutable int counter (animation timers on
 * visualized outputs). Same method names as Catnip.
 */
public class IntAttached<V> {

	private int first;
	private final V value;

	protected IntAttached(int first, V value) {
		this.first = first;
		this.value = value;
	}

	public static <V> IntAttached<V> with(int number, V value) {
		return new IntAttached<>(number, value);
	}

	public static <V> IntAttached<V> withZero(V value) {
		return new IntAttached<>(0, value);
	}

	public int getFirst() {
		return first;
	}

	public V getValue() {
		return value;
	}

	public void setFirst(int first) {
		this.first = first;
	}

	public void increment() {
		first++;
	}

	public void decrement() {
		first--;
	}

	public boolean isZero() {
		return first == 0;
	}

	public boolean isOrBelowZero() {
		return first <= 0;
	}

}
