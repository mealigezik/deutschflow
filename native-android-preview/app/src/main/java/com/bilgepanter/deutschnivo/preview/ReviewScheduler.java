package com.bilgepanter.deutschnivo.preview;

/** FSRS-6 implementation matching public.deutschakademie_fsrs6 on the existing server. */
final class ReviewScheduler {
    static final long MINUTE = 60_000L;
    static final long DAY = 24 * 60 * MINUTE;
    static final long MAX_INTERVAL=36500L*DAY;
    private static final double[] W={0.212,1.2931,2.3065,8.2956,6.4133,0.8334,3.0194,0.001,1.8722,0.1666,0.796,1.4835,0.0614,0.2629,1.6483,0.6014,1.8729,0.5425,0.0912,0.0658,0.1542};
    enum Rating { AGAIN, HARD, GOOD, EASY }
    static final class State {
        final long due, interval, last;
        final int reviews, correct;
        final double stability,difficulty;
        State(long due,long interval,long last,int reviews,int correct,double stability,double difficulty) {
            this.due=due;this.interval=interval;this.last=last;this.reviews=reviews;this.correct=correct;this.stability=stability;this.difficulty=difficulty;
        }
    }
    static final class Calculation {
        final double stability,difficulty,retrievability;final long interval;
        Calculation(double s,double d,double r,long i){stability=s;difficulty=d;retrievability=r;interval=i;}
    }
    static double clamp(double x,double min,double max){return Math.max(min,Math.min(max,x));}
    static Calculation fsrs(Double priorS,Double priorD,double elapsed,int grade){
        if(grade<1||grade>4)throw new IllegalArgumentException("Invalid rating");
        double s,d,r;
        double factor=Math.pow(.9,-1/W[20])-1;
        if(priorS==null||priorD==null){
            s=W[grade-1];d=W[4]-Math.exp(W[5]*(grade-1))+1;r=1;
        }else{
            double oldS=Math.max(.01,priorS),oldD=clamp(priorD,1,10);
            elapsed=Math.max(0,elapsed);
            r=Math.pow(1+factor*elapsed/oldS,-W[20]);
            d=W[7]*(W[4]-Math.exp(W[5]*3)+1)+(1-W[7])*(oldD-W[6]*(grade-3)*(10-oldD)/9);
            if(elapsed<1){
                double inc=Math.exp(W[17]*(grade-3+W[18]))*Math.pow(oldS,-W[19]);
                s=oldS*(grade>=2?Math.max(1,inc):Math.min(1,inc));
            }else if(grade==1){
                s=Math.min(oldS,W[11]*Math.pow(oldD,-W[12])*(Math.pow(oldS+1,W[13])-1)*Math.exp(W[14]*(1-r)));
            }else{
                s=oldS*(1+Math.exp(W[8])*(11-oldD)*Math.pow(oldS,-W[9])*(Math.exp(W[10]*(1-r))-1)*(grade==2?W[15]:1)*(grade==4?W[16]:1));
            }
        }
        s=clamp(s,.01,36500);d=clamp(d,1,10);
        long interval=grade==1?10*MINUTE:Math.max(1L,(long)Math.rint(s))*DAY;
        return new Calculation(s,d,r,interval);
    }
    static State review(State prior, Rating rating, long now) {
        long effective=prior==null?now:Math.max(now,prior.last);
        Calculation c=fsrs(prior==null?null:prior.stability,prior==null?null:prior.difficulty,
            prior==null?0:(effective-prior.last)/(double)DAY,rating.ordinal()+1);
        int n=prior==null?0:prior.reviews,correct=prior==null?0:prior.correct;
        if(rating==Rating.GOOD||rating==Rating.EASY)correct++;
        return new State(effective+c.interval,c.interval,effective,n+1,correct,c.stability,c.difficulty);
    }
    private ReviewScheduler() {}
}
