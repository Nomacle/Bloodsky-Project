package com.gitst.bloodsky.campaign;

/** One call per campaign or per rehearsal. All transitions use the owning active clock. */
public final class Telephone {
    public enum Phase {IDLE,RINGING,ANSWERED,MESSAGE,ENDED}
    public Phase phase=Phase.IDLE;
    public long began=-1,picked=-1;
    public void ring(long tick){
        if(phase==Phase.IDLE){phase=Phase.RINGING;began=tick;}
    }
    public boolean answer(long tick){
        if(phase!=Phase.RINGING)return false;
        phase=Phase.ANSWERED;picked=tick;return true;
    }
    public boolean update(long tick){
        Phase before=phase;
        if(picked>=0)phase=tick-picked>=120?Phase.ENDED:tick>picked?Phase.MESSAGE:Phase.ANSWERED;
        return before!=phase;
    }
    public boolean rings(long tick){return phase==Phase.RINGING&&tick-began<1200;}
}
