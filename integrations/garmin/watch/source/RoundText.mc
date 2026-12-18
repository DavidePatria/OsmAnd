import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;

//! Fit a short label inside a round watch face. A line's usable width is the
//! circle chord at the line's vertical extent, so lines nearer the bezel are
//! narrower. The same corner-inside-circle rule is used by JunctionLabelLayout.
module RoundText {
    //! Widest centred text box that stays inside the circle for a box at y.
    function limit(width as Number, height as Number, y as Numeric, boxHeight as Number) as Number {
        var r=(width<height?width:height)/2.0-3;
        var cy=height/2.0;
        var top=y-cy,bottom=y+boxHeight-cy;
        var dy=(top<0?-top:top)>(bottom<0?-bottom:bottom)?(top<0?-top:top):(bottom<0?-bottom:bottom);
        if (dy>=r) { return 0; }
        var value=2.0*Math.sqrt(r*r-dy*dy)-8;
        return value<0?0:value;
    }
    //! One line when it fits anchorY, otherwise the two-line split closest to
    //! balanced that fits. upward stacks the extra line above anchorY (a label
    //! anchored to the bottom, e.g. under a diagram); otherwise below it.
    function fit(dc as Dc, text as String, font as Graphics.FontType, anchorY as Numeric, width as Number, height as Number, upward as Boolean) as Array<String> {
        var lineHeight=dc.getFontHeight(font);
        var one=limit(width,height,anchorY,lineHeight);
        if (text.length()==0 || dc.getTextWidthInPixels(text,font)<=one) { return [text]; }
        var topLimit=limit(width,height,upward?anchorY-lineHeight:anchorY,lineHeight);
        var bottomLimit=limit(width,height,upward?anchorY:anchorY+lineHeight,lineHeight);
        var split=-1,balance=-1;
        for (var i=1;i<text.length();i+=1) {
            if (!text.substring(i,i+1).equals(" ")) { continue; }
            var left=dc.getTextWidthInPixels(text.substring(0,i),font);
            if (left>topLimit) { continue; }
            var right=dc.getTextWidthInPixels(text.substring(i+1,text.length()),font);
            if (right>bottomLimit) { continue; }
            var difference=left>right?left-right:right-left;
            if (balance<0 || difference<balance) { balance=difference;split=i; }
        }
        if (split<0) { return [truncate(dc,text,font,one)]; }
        return [text.substring(0,split),truncate(dc,text.substring(split+1,text.length()),font,bottomLimit)];
    }
    function truncate(dc as Dc, text as String, font as Graphics.FontType, maxWidth as Number) as String {
        var value=text;
        while (value.length()>0 && dc.getTextWidthInPixels(value,font)>maxWidth) { value=value.substring(0,value.length()-1); }
        return value;
    }
}
