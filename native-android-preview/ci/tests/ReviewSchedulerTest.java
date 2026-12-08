package com.bilgepanter.deutschnivo.preview;
public class ReviewSchedulerTest {
    public static void main(String[] args) {
        long now=1_000_000_000L;
        var a=ReviewScheduler.review(null,ReviewScheduler.Rating.AGAIN,now);
        assert a.due==now+10*ReviewScheduler.MINUTE && a.correct==0 && a.reviews==1;
        var h=ReviewScheduler.review(null,ReviewScheduler.Rating.HARD,now);
        assert h.interval==12*60*ReviewScheduler.MINUTE;
        var g=ReviewScheduler.review(null,ReviewScheduler.Rating.GOOD,now);
        assert g.due==now+ReviewScheduler.DAY && g.correct==1;
        var e=ReviewScheduler.review(null,ReviewScheduler.Rating.EASY,now);
        assert e.interval==3*ReviewScheduler.DAY;
        var second=ReviewScheduler.review(g,ReviewScheduler.Rating.GOOD,now+g.interval);
        assert second.interval==2*ReviewScheduler.DAY && second.reviews==2 && second.correct==2;
        var reset=ReviewScheduler.review(second,ReviewScheduler.Rating.AGAIN,now);
        assert reset.interval==10*ReviewScheduler.MINUTE && reset.correct==0 && reset.reviews==3;
        for(int i=0;i<20;i++) e=ReviewScheduler.review(e,ReviewScheduler.Rating.EASY,now);
        assert e.interval==180*ReviewScheduler.DAY;
        System.out.println("7 native review scheduler assertions passed");
    }
}
