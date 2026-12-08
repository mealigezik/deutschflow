package com.bilgepanter.deutschnivo.preview;

/** Conservative, deterministic local spaced-repetition scheduler. Cloud FSRS remains server-owned. */
final class ReviewScheduler {
    static final long MINUTE = 60_000L;
    static final long DAY = 24 * 60 * MINUTE;
    enum Rating { AGAIN, HARD, GOOD, EASY }
    static final class State {
        final long due, interval;
        final int reviews, correct;
        State(long due, long interval, int reviews, int correct) {
            this.due=due; this.interval=interval; this.reviews=reviews; this.correct=correct;
        }
    }
    static State review(State prior, Rating rating, long now) {
        long previous = prior == null ? 0 : prior.interval;
        int reviews = prior == null ? 0 : prior.reviews;
        int correct = prior == null ? 0 : prior.correct;
        long interval;
        switch (rating) {
            case AGAIN: interval = 10 * MINUTE; correct=0; break;
            case HARD: interval = Math.max(12*60*MINUTE, previous + previous/5); break;
            case GOOD: interval = Math.max(DAY, previous*2); correct++; break;
            case EASY: interval = Math.max(3*DAY, previous*3); correct++; break;
            default: throw new IllegalArgumentException("Invalid rating");
        }
        interval=Math.min(180*DAY, interval);
        return new State(now+interval,interval,reviews+1,correct);
    }
    private ReviewScheduler() {}
}
