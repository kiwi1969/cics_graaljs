package com.kiwi1969.graaljs;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

@ApplicationPath("/restapi")
public class RestApplication extends Application {
    // Leave empty. Liberty automatically scans for @Path annotations.
}
