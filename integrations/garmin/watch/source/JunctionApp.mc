import Toybox.Application;
import Toybox.Lang;
import Toybox.System;
import Toybox.WatchUi;

const JUNCTION_BUILD_ID = "T09-1";

//! Shared scene state and renderer, with build-selected replay or echo input.
class JunctionApp extends Application.AppBase {
    var echo as EchoClient = new EchoClient();
    var nav as NavigationState = new NavigationState();
    var input as InputAdapter;
    var page as Number = 0;

    function initialize() {
        AppBase.initialize();
        input=createInput(self);
    }

    function onStart(state as Dictionary?) as Void {
        var fromGlance = state != null && state.hasKey(:launchedFromGlance) && state[:launchedFromGlance] == true;
        System.println("JUNCTION_START build=" + JUNCTION_BUILD_ID + " fromGlance=" + fromGlance);
        input.start();
    }

    function onStop(state as Dictionary?) as Void {
        // Best-effort only: Garmin may terminate an app without calling onStop.
        System.println("JUNCTION_STOP");
        input.stop();
    }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        return [ new JunctionView(), new JunctionDelegate() ];
    }
}

function getApp() as JunctionApp {
    return Application.getApp() as JunctionApp;
}
