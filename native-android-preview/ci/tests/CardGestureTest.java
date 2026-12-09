package com.bilgepanter.deutschnivo.preview;
final class CardGestureTest {
    static void expect(float x,float y,CardGesture.Direction d){
        if(CardGesture.direction(x,y,42)!=d)throw new AssertionError(x+","+y);
    }
    public static void main(String[] args){
        expect(-100,0,CardGesture.Direction.LEFT);expect(100,5,CardGesture.Direction.RIGHT);
        expect(2,-100,CardGesture.Direction.UP);expect(5,100,CardGesture.Direction.DOWN);
        expect(20,0,CardGesture.Direction.NONE);expect(0,-41,CardGesture.Direction.NONE);
        expect(90,90,CardGesture.Direction.NONE);expect(0,0,CardGesture.Direction.NONE);
        expect(42,0,CardGesture.Direction.RIGHT);expect(10,-43,CardGesture.Direction.UP);
        assert StudyRoute.priority("TestDaF & bağlaçlar") < StudyRoute.priority("Grafik & istatistik");
        assert StudyRoute.priority("Grafik & istatistik") < StudyRoute.priority("HAWK kelime defteri");
        assert StudyRoute.priority("HAWK kelime defteri") < StudyRoute.priority("unknown");
        System.out.println("10 four-direction gesture cases and 3 TestDaF category priorities passed.");
    }
}
