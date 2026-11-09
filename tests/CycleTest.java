package app.gifttapper;

final class CycleTest {
    public static void main(String[] args) {
        Cycle cycle = new Cycle(2);
        check(cycle.isContinue() && !cycle.isDone());
        check(cycle.advance() == 1000 && !cycle.isContinue());
        check(cycle.advance() == 3000 && cycle.isContinue() && !cycle.isDone());
        check(cycle.advance() == 1000 && !cycle.isContinue());
        check(cycle.advance() == 3000 && cycle.isDone());
        System.out.println("CycleTest passed");
    }
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
}
