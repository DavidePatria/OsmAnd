import Toybox.Graphics;
import Toybox.Lang;
import Toybox.System;
import Toybox.WatchUi;

class JunctionView extends WatchUi.View {
    private var _loggedDraw as Boolean = false;
    private var _last as String = "";
    private var _previousStatus as String = "";
    private var _sampledMemoryPeak as Number = 0;
    private var _renderer as JunctionRenderer = new JunctionRenderer();
    function initialize() { View.initialize(); }
    function onUpdate(dc as Dc) as Void {
        var app=getApp();
        if (REPLAY_MODE || NAVIGATION_MODE) {
            var now=app.input.now();
            var currentStatus=app.nav.status(now);
            if (currentStatus.equals("arrived") && !_previousStatus.equals("arrived")) { app.page=0; }
            _previousStatus=currentStatus;
            if (app.page==0) { _renderer.draw(dc,app.nav,now,app.input.paused()); }
            else { drawPage(dc,app.nav,now,app.page); }
            var status=app.nav.status(now), scene=app.nav.scene();
            if (app.page==0) { app.input.didDraw(scene,status); }
            else { app.input.didDraw(null,"unavailable"); }
            var memory=System.getSystemStats();
            if (memory.usedMemory>_sampledMemoryPeak) {
                _sampledMemoryPeak=memory.usedMemory;
                System.println("JUNCTION_MEMORY sampledUsed="+memory.usedMemory+" free="+memory.freeMemory);
            }
            var distance=app.nav.displayDistance(now);
            var key=status+":"+app.nav.sequence()+":"+distance;
            if (!_last.equals(key)) {
                _last=key;
                var visible=status.equals("active") && scene!=null && !scene["geometryMode"].equals("unavailable");
                System.println("JUNCTION_DRAW seq="+app.nav.sequence()+" state="+status+" mode="+(!visible?"unavailable":scene["geometryMode"])+
                    " paths="+(!visible?0:scene["paths"].size())+" anchors="+(!visible?0:scene["anchors"].size())+
                    " distance="+(distance==null?"unavailable":distance.toString())+" elapsedMs="+now);
            }
        } else {
            dc.setColor(Graphics.COLOR_BLACK,Graphics.COLOR_BLACK);dc.clear();
            dc.setColor(Graphics.COLOR_WHITE,Graphics.COLOR_BLACK);
            dc.drawText(dc.getWidth()/2,190,Graphics.FONT_MEDIUM,"Junction",Graphics.TEXT_JUSTIFY_CENTER);
            dc.drawText(dc.getWidth()/2,240,Graphics.FONT_SMALL,"BUILD "+JUNCTION_BUILD_ID,Graphics.TEXT_JUSTIFY_CENTER);
            var replyId=app.echo.getReplyId();
            dc.drawText(dc.getWidth()/2,290,Graphics.FONT_SMALL,"ECHO TEST "+replyId,Graphics.TEXT_JUSTIFY_CENTER);
            app.echo.didDrawReply(replyId);
        }
        if (!_loggedDraw) {
            System.println("JUNCTION_FRAME build="+JUNCTION_BUILD_ID+" width="+dc.getWidth()+" height="+dc.getHeight());
            _loggedDraw=true;
        }
        app.input.afterFrame();
    }
    private function drawPage(dc as Dc, state as NavigationState, now as Number, page as Number) as Void {
        dc.setColor(Graphics.COLOR_BLACK,Graphics.COLOR_BLACK);dc.clear();
        var cx=dc.getWidth()/2, scale=dc.getHeight()/454.0;
        dc.setColor(Graphics.COLOR_WHITE,Graphics.COLOR_BLACK);
        if (page==2) {
            drawClock(dc);
        } else {
            dc.drawText(cx,85*scale,Graphics.FONT_SMALL,"TIME REMAINING",Graphics.TEXT_JUSTIFY_CENTER);
            var scene=state.scene(), remaining="--";
            if (state.status(now).equals("active") && scene!=null && scene.hasKey("remainingTimeSeconds")) {
                var minutes=(scene["remainingTimeSeconds"]+59)/60;
                remaining=(minutes/60)+":"+(minutes%60).format("%02d");
            }
            dc.drawText(cx,130*scale,Graphics.FONT_LARGE,remaining,Graphics.TEXT_JUSTIFY_CENTER);
            var turn="NEXT TURN",road="",maneuver="";
            if (state.status(now).equals("active") && scene!=null) {
                maneuver=scene["maneuver"];turn=turnLabel(maneuver);road=scene["roadName"];
            }
            dc.drawText(cx,255*scale,Graphics.FONT_SMALL,turn,Graphics.TEXT_JUSTIFY_CENTER);
            var distance=state.displayDistance(now);
            var distanceLabel="--";
            if (distance!=null) { distanceLabel=distance<1000?distance+" m":(distance/1000.0).format("%.1f")+" km"; }
            var arrow=arrowDirection(maneuver);
            if (arrow!=0) { drawTurnArrow(dc,130*scale,320*scale,scale,arrow); }
            dc.drawText(arrow==0?cx:270*scale,295*scale,Graphics.FONT_MEDIUM,distanceLabel,Graphics.TEXT_JUSTIFY_CENTER);
            if (road.length()>0) {
                var roadFont=Graphics.FONT_XTINY, roadY=350*scale, lineHeight=dc.getFontHeight(roadFont);
                var lines=RoundText.fit(dc,road,roadFont,roadY,dc.getWidth(),dc.getHeight(),false);
                for (var i=0;i<lines.size();i+=1) {
                    var ly=roadY+i*lineHeight;
                    dc.drawText(cx,ly,roadFont,lines[i],Graphics.TEXT_JUSTIFY_CENTER);
                }
            }
        }
    }
    private function turnLabel(maneuver as String) as String {
        if (maneuver.equals("TL") || maneuver.equals("TSLL") || maneuver.equals("TSHL")) {return "TURN LEFT";}
        if (maneuver.equals("TR") || maneuver.equals("TSLR") || maneuver.equals("TSHR")) {return "TURN RIGHT";}
        if (maneuver.equals("KL")) {return "KEEP LEFT";}
        if (maneuver.equals("KR")) {return "KEEP RIGHT";}
        if (maneuver.equals("TU") || maneuver.equals("TRU")) {return "U-TURN";}
        if (maneuver.equals("C")) {return "CONTINUE";}
        if (maneuver.find("EXIT")!=null || maneuver.find("RN")!=null) {return "ROUNDABOUT";}
        return "NEXT TURN";
    }
    private function drawClock(dc as Dc) as Void {
        var clock=System.getClockTime(),scale=dc.getHeight()/454.0;
        var hours=clock.hour.format("%02d"),minutes=clock.min.format("%02d");
        var font=Graphics.FONT_NUMBER_HOT,gap=(18*scale).toNumber();
        var width=dc.getTextWidthInPixels(hours,font)+gap+dc.getTextWidthInPixels(minutes,font);
        if (width>dc.getWidth()*0.85) {
            font=Graphics.FONT_NUMBER_MEDIUM;
            width=dc.getTextWidthInPixels(hours,font)+gap+dc.getTextWidthInPixels(minutes,font);
        }
        var x=(dc.getWidth()-width)/2,y=(dc.getHeight()-dc.getFontHeight(font))/2;
        dc.drawText(x,y,font,hours,Graphics.TEXT_JUSTIFY_LEFT);
        var colonX=x+dc.getTextWidthInPixels(hours,font)+gap/2;
        dc.fillCircle(colonX,y+dc.getFontHeight(font)*0.37,3*scale);
        dc.fillCircle(colonX,y+dc.getFontHeight(font)*0.63,3*scale);
        dc.drawText(x+dc.getTextWidthInPixels(hours,font)+gap,y,font,minutes,Graphics.TEXT_JUSTIFY_LEFT);
    }
    //! Leave roundabouts and U-turns to the diagram rather than drawing a misleading arrow.
    private function arrowDirection(maneuver as String) as Number {
        if (maneuver.equals("TL")) {return -1;}
        if (maneuver.equals("TR")) {return 1;}
        if (maneuver.equals("TSLL") || maneuver.equals("KL")) {return -3;}
        if (maneuver.equals("TSLR") || maneuver.equals("KR")) {return 3;}
        if (maneuver.equals("C")) {return 2;}
        return 0;
    }
    private function drawTurnArrow(dc as Dc,x as Numeric,y as Numeric,scale as Numeric,direction as Number) as Void {
        dc.setPenWidth((5*scale).toNumber());
        if (direction==2) {
            dc.drawLine(x,y+19*scale,x,y-18*scale);
            dc.drawLine(x,y-18*scale,x-10*scale,y-7*scale);
            dc.drawLine(x,y-18*scale,x+10*scale,y-7*scale);
        } else if (direction==3 || direction==-3) {
            var sign=direction/3;
            dc.drawLine(x,y+19*scale,x,y+5*scale);
            dc.drawLine(x,y+5*scale,x+sign*18*scale,y-13*scale);
            dc.drawLine(x+sign*18*scale,y-13*scale,x+sign*5*scale,y-13*scale);
            dc.drawLine(x+sign*18*scale,y-13*scale,x+sign*18*scale,y);
        } else {
            dc.drawLine(x,y+19*scale,x,y-5*scale);
            dc.drawLine(x,y-5*scale,x+direction*19*scale,y-5*scale);
            dc.drawLine(x+direction*19*scale,y-5*scale,x+direction*9*scale,y-15*scale);
            dc.drawLine(x+direction*19*scale,y-5*scale,x+direction*9*scale,y+5*scale);
        }
    }
}
