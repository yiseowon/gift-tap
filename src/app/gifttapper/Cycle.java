package app.gifttapper;

final class Cycle {
    private int remaining;
    private boolean nextIsContinue = true;

    Cycle(int rounds) { remaining = rounds; }

    boolean isContinue() { return nextIsContinue; }
    boolean isDone() { return remaining == 0; }
    int advance() {
        if (nextIsContinue) {
            nextIsContinue = false;
            return 1000;
        }
        nextIsContinue = true;
        remaining--;
        return 3000;
    }
}
