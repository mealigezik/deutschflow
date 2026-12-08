package com.bilgepanter.deutschnivo.preview;
public class ReviewSchedulerTest {
    private static void check(Double[] prior,double elapsed,int rating,double s,double d,long i,double r) {
        var c=ReviewScheduler.fsrs(prior[0],prior[1],elapsed,rating);
        assert Math.abs(c.stability-s)<1e-8 : "Stability mismatch: "+rating;
        assert Math.abs(c.difficulty-d)<1e-8 : "Difficulty mismatch: "+rating;
        assert Math.abs(c.retrievability-r)<1e-8 : "Retrievability mismatch: "+rating;
        assert c.interval==i : "Interval mismatch: "+rating;
    }
    public static void main(String[] args) {
        // Golden outputs read from production FSRS function on 2026-12-08, no user data.
        check(new Double[]{null,null},0d,1,0.212d,6.4133d,600000L,1d);
        check(new Double[]{null,null},0d,2,1.2931d,5.11217070560105d,86400000L,1d);
        check(new Double[]{null,null},0d,3,2.3065d,2.11810397045901d,172800000L,1d);
        check(new Double[]{null,null},0d,4,8.2956d,1d,691200000L,1d);
        check(new Double[]{2.3065d,5d},0.25d,1,0.775083982855898d,8.34176236929684d,600000L,0.984548857453617d);
        check(new Double[]{2.3065d,5d},0.25d,2,2.3065d,6.66599536929684d,172800000L,0.984548857453617d);
        check(new Double[]{2.3065d,5d},0.25d,3,2.3065d,4.99022836929684d,172800000L,0.984548857453617d);
        check(new Double[]{2.3065d,5d},0.25d,4,3.94605406796948d,3.31446136929684d,345600000L,0.984548857453617d);
        check(new Double[]{8.2956d,3d},9d,1,1.31564949229184d,7.68437596929684d,600000L,0.894303776245795d);
        check(new Double[]{8.2956d,3d},9d,2,24.3087742417074d,5.33830216929684d,2073600000L,0.894303776245795d);
        check(new Double[]{8.2956d,3d},9d,3,34.9220952472686d,2.99222836929684d,3024000000L,0.894303776245795d);
        check(new Double[]{8.2956d,3d},9d,4,58.1643629486094d,1d,5011200000L,0.894303776245795d);
        check(new Double[]{36500d,10d},36500d,4,36500d,9.98522836929684d,3153600000000L,0.9d);
        long now=1_000_000_000L;
        var a=ReviewScheduler.review(null,ReviewScheduler.Rating.AGAIN,now);
        assert a.due==now+10*ReviewScheduler.MINUTE && a.correct==0 && a.reviews==1;
        var g=ReviewScheduler.review(null,ReviewScheduler.Rating.GOOD,now);
        assert g.due==now+2*ReviewScheduler.DAY && g.correct==1;
        var next=ReviewScheduler.review(g,ReviewScheduler.Rating.GOOD,now+g.interval);
        assert next.correct==2 && next.reviews==2 && next.last==now+g.interval;
        var reset=ReviewScheduler.review(next,ReviewScheduler.Rating.AGAIN,now);
        assert reset.interval==10*ReviewScheduler.MINUTE && reset.correct==2 && reset.reviews==3 && reset.last>=next.last;
        System.out.println("13 server FSRS comparison cases and 4 persistent review transitions passed");
    }
}
