package kotlin;

import java.io.Serializable;

public final class Pair<A, B> implements Serializable {
    private final A first;
    private final B second;

    public Pair(A first, B second) {
        this.first = first;
        this.second = second;
    }

    public A getFirst() {
        return first;
    }

    public B getSecond() {
        return second;
    }

    public A component1() {
        return first;
    }

    public B component2() {
        return second;
    }
}
