package com.kiwi1969.graaljs;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.util.Collections;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Engine;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.ResourceLimits;
import org.graalvm.polyglot.Source;

public final class JavaScript {

    static Engine sharedengine = null;

    private static final ScriptCacheManager cacheManager = new ScriptCacheManager();

    public static ScriptCacheManager getCacheManager() {
        return cacheManager;
    }

    private static final Set<Integer> ACTIVE_DEBUG_PORTS = Collections.synchronizedSet(new HashSet<>());
    private static final Object PORT_LOCK = new Object();

    /* one off process when class loads in CICS, or on first execution*/
    static {
        System.setProperty("polyglotimpl.AttachLibraryFailureAction", "ignore");
        if (sharedengine == null)
            initEngine();
        //System.out.println(versionString()); /* Note this runs init() if engine == null) */
    }

    static synchronized void initEngine() {

        if ( sharedengine == null) {

            sharedengine = Engine.newBuilder()
                .option("engine.WarnInterpreterOnly", "false")
                .build();
        }
    }

    //Main for when run from command prompt
    public static void main(String[] args) {
        //versionString();
        if (sharedengine == null)
            initEngine();
        final long maxStatements = -1;
        final long timeoutMs = -1;
        String output = eval("print('Hello from GraalJS!');", "latest", false, false, maxStatements, timeoutMs);
        System.out.println(output);
    }

    //Evaluate a program from supplied String
    public static String eval(String scriptString, String ecma, boolean bInfo, boolean bDebug, long maxStatements, long timeoutMs) {
        try {
            final String languageId = "js";
            final Source source = Source.newBuilder(languageId, scriptString, "literalInput").cached(false).build();
            final int scriptLength = scriptString.length();
            final String info = languageId + " (ecma version = " + ecma + ", Source Length = " + scriptLength + " bytes):";
            
            return executeEngine(source, info, ecma, bInfo, bDebug, maxStatements, timeoutMs);

        } catch (Exception e) {
            return "{\"error\": \"Error executing script: " + e.getMessage() + "\"}";
        }
    }

    // File-based evaluation (High-Performance Cached Production Flow)
    public static String evalpath(String scriptLocation, String ecma, boolean bInfo, boolean bDebug, long maxStatements, long timeoutMs) {
    try {
        final Source scriptSource = cacheManager.getScriptSource(scriptLocation);
        final String languageId = scriptSource.getLanguage();
        final int scriptLength = scriptSource.getLength();
        final String info = languageId + " (ecma version = " + ecma + ", Source Length = " + scriptLength + " bytes):";
        
        return executeEngine(scriptSource, info, ecma, bInfo, bDebug, maxStatements, timeoutMs);

    } catch (Exception e) {
        // Catches IOException, RuntimeException, and anything else uniformly
        return "{\"error\": \"Error executing script from location [" + scriptLocation + "]: " + e.getMessage() + "\"}";
    }
}

    public static boolean isURL(String input) {
        try {
            URI uri = new URI(input);
            // A URL must have a scheme (e.g., http, https, ftp, file)
            return uri.getScheme() != null;
        } catch (Exception e) {
            return false; // Not a valid URL structure, likely a standard file path
        }
    }

    private static String getBuildVersion() {
        Properties props = new Properties();
        // Load the filtered properties file from the classpath
        try (InputStream is = JavaScript.class.getResourceAsStream("/version.properties")) {
            if (is != null) {
                props.load(is);
                return props.getProperty("graal.version");
            }
        } catch (Exception e) {
            // Quiet fallback
        }
        return "Unknown";
    }

    public static String versionString() {

        StringBuilder sb = new StringBuilder();
        sb.append("GraalRS v1.0\n");
        sb.append("Copyright (c) 2026 Russell Shaw. All Rights Reserved\n");

        if (sharedengine == null)
            initEngine();

        String vmName = System.getProperty("java.vm.name");
    
        // Fallback or secondary check using the vendor name if needed
        if (vmName == null) {
            vmName = System.getProperty("java.vm.vendor", "Unknown JVM");
        }

        sb.append("JVM = " + vmName + "\n");
        sb.append("Graal version " + getBuildVersion() + "\n");
        sb.append("Execution Mode = " + sharedengine.getImplementationName() + "\n");

        return sb.toString();
    }

    private static String executeEngine(
        Source scriptSource, 
        String info, 
        String ecma, 
        boolean bInfo, 
        boolean bDebug,
        long maxStatements,
        long timeoutMs
    ) {
        final ByteArrayOutputStream outstream = new ByteArrayOutputStream();

        Engine engine = null;
        Context context = null;
        int startPort = 9229;
        int endPort = startPort + 9;
        int chosenPort = -1;

        boolean bDoWarmUp = true; // Always warm up for file-based scripts

        String cacheKey = scriptSource.getPath();

        if (cacheKey != null && cacheManager.isCached(cacheKey)) {
            bDoWarmUp = false; // Already cached or no path supplied - no need to warm up
        }
        
        try {
            if (bDebug) {
                synchronized (PORT_LOCK) {
                    for (int port = startPort; port <= endPort; port++) {
                        if (ACTIVE_DEBUG_PORTS.contains(port)) {
                            continue; 
                        }
                        try (java.net.ServerSocket socket = new java.net.ServerSocket(port)) {
                            socket.isBound();
                            chosenPort = socket.getLocalPort();
                            socket.close();
                            ACTIVE_DEBUG_PORTS.add(chosenPort);
                            break; 
                        } catch (java.io.IOException e) {
                            // Port is already in use, keep trying
                        }
                    }

                    if (chosenPort == -1) {
                        throw new RuntimeException("Failed to allocate a dynamic port for debugging within range " + startPort + "-" + endPort);
                    }

                    final String debugProtocol = "dap"; //inspect seems to not like being in REST interface
                    System.out.println("=========================================================");
                    System.out.println("🎯 DEBUG SESSION STARTED");
                    System.out.println("🔌 Connect your IDE (VS Code) using " + debugProtocol + " to port: " + chosenPort);
                    System.out.println("=========================================================");

                    engine = Engine.newBuilder()
                        .option("engine.WarnInterpreterOnly", "false")
                        .option(debugProtocol, String.valueOf(chosenPort)) 
                        .option(debugProtocol + ".Suspend", "true")      
                        .option(debugProtocol + ".WaitAttached", "true") 
                        .build();

                } // Lock is released here. Next thread will see 'chosenPort' is now locked by GraalJS
            } else {
                engine = sharedengine;
            }

            //Set<String> allowedClasses = ConcurrentHashMap.newKeySet();
            //allowedClasses.add("java.lang.String"); //needed for EBCDIC conversions

            if (!bDoWarmUp) {
                try (Context warmupCtx = Context.newBuilder("js")
                        .allowHostAccess(HostAccess.ALL)
                        .allowHostClassLookup(className -> true)
                        //.allowHostClassLookup(className -> allowedClasses.contains(className))
                        .engine(engine)
                        .option("js.ecmascript-version", ecma)
                        // Prevent console.log or print statements during warmup from polluting finalOutput
                        .out(new ByteArrayOutputStream()) 
                        .build()) {
                    warmupCtx.parse(scriptSource);
                }
                bDoWarmUp = false;
            }

            Context.Builder contextBuilder = Context.newBuilder("js")
                .allowHostAccess(HostAccess.ALL)
                .allowHostClassLookup(className -> true )
                //.allowHostClassLookup(className -> allowedClasses.contains(className))
                .engine(engine)
                .option("js.ecmascript-version", ecma)
                .out(outstream);

            // Only apply the limit if bDebug is false, so developers can step-debug freely
            if (!bDebug && maxStatements > 0) {
                ResourceLimits limits = ResourceLimits.newBuilder()
                    .statementLimit(maxStatements, null)
                    .build();
                contextBuilder.resourceLimits(limits);
            }

            context = contextBuilder.build();

            //For non-debug processing of a file-based script, record execution time for performance metrics
            if (!bDebug &&cacheKey != null) {
                long startTime = System.nanoTime();
                context.eval(scriptSource);
                cacheManager.recordExecutionTime(cacheKey, startTime);
            } else {
                context.eval(scriptSource);
            }

        } catch (Exception e) {
            try {
                outstream.write((e.getClass().getName() + " : " + e.getMessage()).getBytes());
            } catch (java.io.IOException ignored) {}
        } finally {
            if (context != null) {
                context.close();
            }
            if (bDebug && engine != null) {
                engine.close();
            }
        }

        ACTIVE_DEBUG_PORTS.remove(chosenPort);

        String finalOutput = outstream.toString();

        //Do CICS rollback it we have an exception and we are not in warmup mode
        if (!bDoWarmUp && finalOutput.contains("Exception :")) {
            try {
                // Triggers a native CICS SYNCPOINT ROLLBACK on the main T8 thread
                com.ibm.cics.server.Task.getTask().rollback();
            } catch (Exception rollbackEx) {
                System.err.println("Failed to roll back CICS transaction: " + rollbackEx.getMessage());
            }
        }

        return finalOutput;
    }

}