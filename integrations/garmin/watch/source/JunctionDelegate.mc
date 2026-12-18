import Toybox.WatchUi;
import Toybox.Lang;
class JunctionDelegate extends WatchUi.BehaviorDelegate {
    function initialize() { BehaviorDelegate.initialize(); }
    function onNextPage() as Boolean { changePage(1);return true; }
    function onPreviousPage() as Boolean { changePage(-1);return true; }
    private function changePage(delta as Number) as Void {
        if (REPLAY_MODE) { getApp().input.advance(delta);return; }
        getApp().page=(getApp().page+delta+3)%3;
        WatchUi.requestUpdate();
    }
    function onSelect() as Boolean { getApp().input.togglePause();return true; }
    //! Replay keeps the diagram on page 0 and steps frames with Next/Previous;
    //! Menu cycles the turns/clock pages so the simulator can review them.
    function onMenu() as Boolean {
        if (!REPLAY_MODE) { return false; }
        getApp().page=(getApp().page+1)%3;
        WatchUi.requestUpdate();
        return true;
    }
}
