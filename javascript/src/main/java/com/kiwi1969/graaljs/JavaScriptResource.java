package com.kiwi1969.graaljs;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.servlet.http.HttpServletRequest;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/* Define JAX-RS APIs */
@Path("/")

public class JavaScriptResource {

    @Schema(
        type = org.eclipse.microprofile.openapi.annotations.enums.SchemaType.STRING,
        enumeration = {
            "5", "6", "2016", "2017", "2018", "2019", "2020", 
            "2021", "2022", "2023", "2024", "2025", "2026", 
            "latest", "staging"
        },
        description = "Supported ECMA versions"
    )
    public enum EcmaVersion {
        v5, v6, v2016, v2017, v2018, v2019, v2020, v2021, v2022, v2023, v2024, v2025, v2026, latest, staging;

        // This converts the URL string (like "5" or "latest") into the Enum
        public static EcmaVersion fromString(String value) {
            if (value == null) return latest;
            
            String cleanValue = value.trim().toLowerCase();
            
            // If they pass a number like "5", map it to "v5"
            if (Character.isDigit(cleanValue.charAt(0))) {
                return EcmaVersion.valueOf("v" + cleanValue);
            }
            
            // Otherwise map it directly to "latest" or "staging"
            return EcmaVersion.valueOf(cleanValue);
        }

        // This gives you the clean text String for your next method
        public String toText() {
            if (this.name().startsWith("v")) {
                return this.name().substring(1); // Turns "v5" into "5"
            }
            return this.name(); // Returns "latest" or "staging"
        }
    }

    @Schema(
        type = org.eclipse.microprofile.openapi.annotations.enums.SchemaType.STRING,
        enumeration = {"yes", "no"},
        description = "Enable interactive debugger via DAP"
    )
    public enum DebugMode {
        yes, no;

        // JAX-RS calls this to map the incoming URL query text safely
        public static DebugMode fromString(String value) {
            if (value == null) return no; // Safe default
            return DebugMode.valueOf(value.trim().toLowerCase());
        }

        // Quick helper to turn the enum into a standard primitive boolean
        public boolean toBoolean() {
            return this == yes;
        }
    }

    @Schema(
        type = org.eclipse.microprofile.openapi.annotations.enums.SchemaType.STRING,
        enumeration = {"yes", "no"},
        description = "Enable or disable verbose info logging"
    )
    public enum InfoMode {
        yes, no;

        // JAX-RS calls this to map the incoming URL query text safely
        public static InfoMode fromString(String value) {
            if (value == null) return no; // Safe default
            return InfoMode.valueOf(value.trim().toLowerCase());
        }

        // Quick helper to turn the enum into a standard primitive boolean
        public boolean toBoolean() {
            return this == yes;
        }
    }

    /* This executes the given Javascript (supplied via body text) */
    @POST
    @Path("/eval")
    @Consumes("text/javascript")
    @Produces(MediaType.TEXT_PLAIN)
    public Response eval(@QueryParam("ecma") @DefaultValue("latest") EcmaVersion ecma,
                         @QueryParam("info") @DefaultValue("no") InfoMode info,
                         @QueryParam("debug") @DefaultValue("no") DebugMode debug,
                         @QueryParam("maxStatements") @DefaultValue("100000") 
                         @Schema(type = SchemaType.INTEGER, format = "int64", defaultValue = "100000") long maxStatements,
                         @QueryParam("timeoutMs") @DefaultValue("5000") 
                         @Schema(type = SchemaType.INTEGER, format = "int64", defaultValue = "5000") long timeoutMs,
                         @RequestBody(
                            description = "JavaScript code to execute via GraalJS",
                            required = true,
                            content = {
                                @Content(
                                    schema = @Schema(
                                        type = SchemaType.STRING,
                                        defaultValue = "print('Hello, World!');"
                                    )
                                )
                            }
                         ) String js,
                         @Context HttpServletRequest request) {
        boolean bInfo = info.toBoolean();
        boolean bDebug = debug.toBoolean();
        String version = ecma.toText();

        long startTime = System.nanoTime();
        Object resultString = null;
        Throwable caughtException = null;

        try {
            resultString = JavaScript.eval(js, version, bInfo, bDebug, maxStatements, timeoutMs);
            return Response.ok().entity(resultString).build();
        } catch (Throwable t) {
            caughtException = t;
            throw t;
        } finally {
            logHttp(request, "/eval", caughtException, startTime, "");
        }
    }


    /* This executes the given Javascript given as a file path */
    @GET
    @Path("/evalpath")
    @Produces(MediaType.TEXT_PLAIN)

    public Response evalpath(@QueryParam("ecma") @DefaultValue("latest") EcmaVersion ecma,
                             @QueryParam("info") @DefaultValue("no") InfoMode info,
                             @QueryParam("debug") @DefaultValue("no") DebugMode debug,
                             @QueryParam("maxStatements") @DefaultValue("100000") 
                             @Schema(type = SchemaType.INTEGER, format = "int64", defaultValue = "100000") long maxStatements,
                             @QueryParam("timeoutMs") @DefaultValue("5000") 
                             @Schema(type = SchemaType.INTEGER, format = "int64", defaultValue = "000") long timeoutMs,
                             @QueryParam("filepath") @DefaultValue("scripts/hello.js") String filepath,
                             @Context HttpServletRequest request) {
        boolean bInfo = info.toBoolean();
        boolean bDebug = debug.toBoolean();
        String version = ecma.toText();

        long startTime = System.nanoTime();
        Object resultString = null;
        Throwable caughtException = null;

        try {
            resultString = JavaScript.evalpath(filepath, version, bInfo, bDebug, maxStatements, timeoutMs);
            return Response.ok().entity(resultString).build();      
        } catch (Throwable t) {
            caughtException = t; // Capture exceptions so you can audit engine failures too
            throw t;
        } finally {
            logHttp(request, "/evalpath", caughtException, startTime, filepath);
        }
    }

    /* This executes the given Javascript given as a file path */
    @GET
    @Path("/deleteCacheEntry")
    @Produces(MediaType.TEXT_PLAIN)

    public Response deleteCacheEntry(@QueryParam("filepath") @DefaultValue("scripts/hello.js") String filepath,
                                     @Context HttpServletRequest request) {

        long startTime = System.nanoTime();
        Object resultString = null;
        Throwable caughtException = null;

        try {
            resultString = JavaScript.getCacheManager().evict(filepath)
                ? "Cache entry for '" + filepath + "' successfully evicted."
                : "No cache entry found for '" + filepath + "'.";
            return Response.ok().entity(resultString).build();
        } catch (Throwable t) {
            caughtException = t; // Capture exceptions so you can audit engine failures too
            throw t;
        } finally {
            logHttp(request, "/deleteCacheEntry", caughtException, startTime, filepath);
        }
    }

    /* Program info */
    @GET
    @Path("/about")
    @Produces(MediaType.TEXT_PLAIN)
    
    public Response about(@Context HttpServletRequest request) {
        long startTime = System.nanoTime();
        Object resultString = null;
        Throwable caughtException = null;

        try {
            resultString = JavaScript.versionString();
            return Response.ok().entity(resultString).build();
        } catch (Throwable t) {
            caughtException = t; // Capture exceptions so you can audit engine failures too
            throw t;
        } finally {
            logHttp(request, "/about", caughtException, startTime, "");
        }
    }

    private static void logHttp(HttpServletRequest request, String methodName, Throwable caughtException, long startTime, String filepath) {
        long durationMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
        String callerIp = request != null ? request.getRemoteAddr() : "Unknown IP";

        if (caughtException != null) {
            // Optional: You can create a failure logging flag later
            ExecutionLogger.logExecution(
                "REST_API_ERROR", methodName, filepath, callerIp + " (" + caughtException.getMessage() + ")", durationMs
            );
        } else {
            ExecutionLogger.logExecution(
                "REST_API", methodName, filepath, callerIp, durationMs
            );
        }
    }

}
