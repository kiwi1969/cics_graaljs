package com.kiwi1969.graaljs;

import com.ibm.cics.server.CCSIDErrorException;
import com.ibm.cics.server.Channel;
import com.ibm.cics.server.ChannelErrorException;
import com.ibm.cics.server.CodePageErrorException;
import com.ibm.cics.server.Container;
import com.ibm.cics.server.ContainerErrorException;
import com.ibm.cics.server.InvalidRequestException;
import com.ibm.cics.server.LengthErrorException;
import com.ibm.cics.server.Task;
import com.ibm.cics.server.invocation.CICSProgram;

//Receive requests from CICS and run the JavaScript code
//Commands and params are passed in via CICS containers, and the output is returned in a container

//Input containers:
//=================
//COMMAND - the command to run (ABOUT, DELETE, EVAL, EVALPATH)

//ECMA_VERSION - the ECMAScript version to use (default = "latest")
//DEBUG - optional flag to enable debug mode (default = "no")
//INFO - optional flag to enable info mode (default = "no")
//MAX_STATEMENTS - optional max statements to execute (default = 100000)
//TIMEOUT_MS - optional timeout in milliseconds (default = 5000)
//SCRIPTNAME - the filename of the script to run
//SCRIPT - a string containing the inline script to run (if SCRIPTNAME is not supplied)

//Output containers:
//==================
//JS_OUT - the output of the script (if successful)
//JS_ERROR - the error message (if an error occurred)


public class CicsMain {
    
    @CICSProgram("GRAALJS")
    public void runjs() {

        long maxStatements = 100000; // Default value
        long timeoutMs = 5000; // Default value
        boolean gotInput = false;
        boolean bDebug = false;
        boolean bInfo = false;
        String outStr = "";
        String errStr = "";
        String ecma = "";
        String debug = "no";
        String info = "no";
        String filepath = "";
        String command = "";
        Task t = Task.getTask();
        String caller = t.getInvokingProgramName();
        Channel channel = t.getCurrentChannel();

        if (channel == null) {
            System.err.print("No CICS Channel supplied to GRAALJS");
            return;
        }

        try {
            Container commandContainer = channel.getContainer("COMMAND");
            command = commandContainer.getString().toUpperCase();
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            command = "";
        }

        long startTime = System.nanoTime();
        Throwable caughtException = null;

        switch (command) {

            case "ABOUT":
                try {
                    outStr = JavaScript.versionString();
                } catch (Throwable mythrowable) {
                    caughtException = mythrowable; // Capture exceptions so you can audit engine failures too
                    throw mythrowable;
                } finally {
                    logLink(caller, "/about", caughtException, startTime, "");
                }
                return;

            case "DELETE":
                try {
                    outStr = JavaScript.getCacheManager().evict(filepath)
                        ? "Cache entry for '" + filepath + "' successfully evicted."
                        : "No cache entry found for '" + filepath + "'.";
                } catch (Throwable mythrowable) {
                    caughtException = mythrowable;
                    throw mythrowable;
                } finally {
                    logLink(caller, "/deleteCacheEntry", caughtException, startTime, filepath);
                }
                return;

            case "EVAL":
                break;

            case "EVALPATH":
                break;

            default:
                errStr = "Invalid command supplied to GRAALRS: " + command + ". Valid commands are: ABOUT, DELETE,EVAL, EVALPATH";
                try {
                    channel.createContainer("JS_ERROR").putString(errStr);
                } catch (InvalidRequestException | ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException e) {
                    System.err.print(e.getClass().getName() + " : " + e.getMessage());
                }
                return;
        }

        try {
            Container ecmaContainer = channel.getContainer("ECMA_VERSION");
            ecma = ecmaContainer.getString().toLowerCase();
            if (ecma.isEmpty()) {
                ecma = "latest";
            } else if (ecma.equals("v5") || ecma.equals("v6") || ecma.equals("v7") || ecma.equals("v8") || ecma.equals("v9") || ecma.equals("v10")) {
                // Do nothing, valid version
            } else if (ecma.equals("5") || ecma.equals("6") || ecma.equals("7") || ecma.equals("8") || ecma.equals("9") || ecma.equals("10")) {
                // Do nothing, valid version
            } else if (ecma.equals("latest")) {
                // Do nothing, valid version
            } else {
                System.err.print("Invalid ECMA_VERSION supplied to GRAALJS: " + ecma + ". Defaulting to 'latest'");
                ecma = "latest";
            }
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            ecma = "latest";
        }

        try {
            Container debugContainer = channel.getContainer("DEBUG");
            debug = debugContainer.getString().toLowerCase();
            bDebug = "yes".equals(debug);
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            bDebug = false;
        }

        try {
            Container infoContainer = channel.getContainer("INFO");
            info = infoContainer.getString().toLowerCase();
            bInfo = "yes".equals(info);
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            bInfo = false;
        }

        try {
            Container maxStatementsContainer = channel.getContainer("MAX_STATEMENTS");
            maxStatements = Integer.parseInt(maxStatementsContainer.getString());
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            maxStatements = 100000; // Default value
        }

        try {
            Container timeoutContainer = channel.getContainer("TIMEOUT_MS");
            timeoutMs = Integer.parseInt(timeoutContainer.getString());
        } catch (ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException | LengthErrorException e) {
            timeoutMs = 5000; // Default value
        }

        try {
            Container urlContainer = channel.getContainer("SCRIPTNAME");
            gotInput = true;
            filepath = urlContainer.getString();
            Exception exception = null;
            try {
                outStr = JavaScript.evalpath(filepath, ecma, bInfo, bDebug, maxStatements, timeoutMs);
            } finally {
                logLink(caller, "/evalpath", exception, startTime, filepath);
            }
        } catch (ContainerErrorException | LengthErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException e) {
            errStr = e.getClass().getName() + " : " + e.getMessage();
        } 

        if (!gotInput) {
            try {
                Container scriptContainer = channel.getContainer("SCRIPT");
                filepath = "inline script";
                String script = scriptContainer.getString();
                Exception exception = null;
                
                try {
                    outStr = JavaScript.eval(script, ecma, bInfo, bDebug, maxStatements, timeoutMs);
                } finally {
                    logLink(caller, "eval", exception, startTime, filepath);
                }

            } catch (ContainerErrorException | LengthErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException e) {
                errStr = e.getClass().getName() + " : " + e.getMessage();
            }
        }

        // Return the output from above, if ran successfully, or the error message if an error occurred
        if (errStr.isEmpty() && !outStr.isEmpty())
            try {
                channel.createContainer("JS_OUT").putString(outStr);
            } catch (InvalidRequestException | ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException e) {
                errStr = e.getClass().getName() + " : " + e.getMessage();
            }

        if (!errStr.isEmpty())
            try {
                channel.createContainer("JS_ERROR").putString(errStr);
            } catch (InvalidRequestException | ContainerErrorException | ChannelErrorException | CCSIDErrorException | CodePageErrorException e) {
                System.err.print(e.getClass().getName() + " : " + e.getMessage());
            }

    }

    private static void logLink(String caller, String methodName,Throwable caughtException, long startTime, String filepath) {
        long durationMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

        if (caughtException != null) {
            // Optional: You can create a failure logging flag later
            ExecutionLogger.logExecution(
                "LINK_API_ERROR", methodName, filepath, caller + " (" + caughtException.getMessage() + ")", durationMs
            );
        } else {
            ExecutionLogger.logExecution(
                "LINK_API", methodName, filepath, caller, durationMs
            );
        }
    }
}