import Toybox.Lang;
import Toybox.Test;

//! The wrapping itself needs a draw context, but the round-face width rule is
//! pure maths and is what decides whether a name line can overflow the bezel.
(:test) function roundTextLimitStaysInsideTheCircle(logger as Test.Logger) as Boolean {
    var w=454,h=454,r=454/2.0-3,cy=h/2.0;
    var cases=[[227,37],[382,37],[350,37],[313,37],[420,37]];
    for (var i=0;i<cases.size();i+=1) {
        var y=cases[i][0],boxHeight=cases[i][1];
        var value=RoundText.limit(w,h,y,boxHeight);
        if (value<0) { return false; }
        if (value==0) { continue; }
        var half=value/2.0;
        var corners=[[-half,y-cy],[half,y-cy],[-half,y+boxHeight-cy],[half,y+boxHeight-cy]];
        for (var c=0;c<corners.size();c+=1) {
            if (corners[c][0]*corners[c][0]+corners[c][1]*corners[c][1]>r*r+0.5) { return false; }
        }
    }
    // Lower lines are narrower than central ones, and the bezel has no room.
    if (RoundText.limit(w,h,382,37)>=RoundText.limit(w,h,227,37)) { return false; }
    if (RoundText.limit(w,h,440,37)>0) { return false; }
    return true;
}
