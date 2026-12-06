# GraalRS

**GraalRS** is a lightweight, open-source JAX-RS web application for executing modern JavaScript (ECMAScript) inside **Open Liberty** and **IBM CICS® Liberty** using **GraalJS**.

Built as a pure-Java, architecture-independent WAR (with zero JVMCI compiler or native `.dll`/`.so`/`.dylib` dependencies), GraalRS runs anywhere **IBM Semeru Runtimes (JDK 25+)** or standard OpenJDK runs—including **x86 Linux, macOS, Windows, and IBM z/OS®**.

---

## Key Features

* **Pure-Java Interpreted Execution:** Runs GraalJS in AST interpreted mode (`DefaultTruffleRuntime`), eliminating platform-specific native libraries and enabling **zIIP-eligible** execution on IBM z/OS.
* **Multiple Invocation Paths:**
  * **RESTful APIs (JAX-RS):** Execute JavaScript payloads over HTTP/HTTPS.
  * **Interactive Web UI & OpenAPI:** Test, inspect, and run scripts directly from the built-in web dashboard or MicroProfile OpenAPI UI.
  * **CICS Link2Liberty:** Invoke JavaScript workloads natively from COBOL, PL/I, or CICS programs via `LINK` channels/containers.
* **Full ECMAScript & Java Interop:** Supports modern ECMAScript standards, `Intl` internationalization (via bundled ICU4J), and direct interoperability with Java / JCICS classes.
* **Debug Adapter Protocol (DAP):** Includes GraalVM DAP tooling for attaching step-through JavaScript debuggers.
* **Extensible by using Java classes:** You can execute any Java classes available in JVM directly from Javascript. 
* **Extensible by using Liberty:** You can add Java classes via **Liberty *features*** or by adding your own JAR files to shared library folder(s) defined in `server.xml`.

---

## Prerequisites

* **Java:** IBM Semeru Runtime Open Edition **JDK 25** (or compatible OpenJDK 25+ runtime)
* **Build Tool:** Apache Maven **3.9+**
* **Runtime:** Open Liberty or IBM CICS Transaction Server with a Liberty JVM server

---

## Quick Start (Local Development)

1. **Clone the repository:**
   ```bash
   git clone https://github.com/kiwi1969/cics_graaljs.git
   cd cics_graaljs/javascript
   ```

2. **Start Open Liberty in dev mode:**
   ```bash
   mvn liberty:dev
   ```

3. **Open the web dashboard:**
   * HTTP: `http://localhost:9080/javascript/`
   * HTTPS: `https://localhost:9443/javascript/`

---

## Building the WAR & CICS Bundle

Run Maven from the repository root (`cics_graaljs/`) to build both the standalone web application and the CICS deployment bundle:

```bash
mvn clean package
```

This produces:
* **Standalone WAR** (for Open Liberty or manual Liberty `dropins/` deployment):
  ```text
  javascript/target/javascript-1.0.0.war
  ```
* **CICS Artifact Bundle** (ready to deploy to zFS and install via a CICS `BUNDLE` resource definition):
  ```text
  javascript-bundle/target/javascript-bundle-1.0.0/
  javascript-bundle/target/javascript-bundle-1.0.0.zip
  ```

Then first time, you need to define a BUNDLE resource in CSD
```
CEDA DEFINE BUNDLE(YOURBUND) GROUP(YOURGRP)
     BUNDLEDIR(/var/cicsts/bundles/javascript-bundle_1.0.0)
     STATUS(ENABLED)
```
*(Replace /var/cicsts/bundles with the exact directory e.g. whatever is configured in your CMCI JVM server's -Dcom.ibm.cics.jvmserver.cmci.bundles.dir property.)*

Note: If you have CMCI server configured with -Dcom.ibm.cics.jvmserver.cmci.bundles.dir property, then you can update settings.xml based upon settings.example.xml (to have correct server, port, credentials) and then use maven to deploy directly to above path
```bash
mvn verify
```

For future build and deploys, you can then use
```bash
mvn clean verify
```

If you don't use CMCI, you would have to copy the bundle folder to Host, and then tag the files
```bash
scp -r javascript-bundle/target/javascript-bundle-1.0.0 YOUR_RACF_ID@YOUR_HOST:/var/cicsts/bundles/
ssh YOUR_RACF_ID@YOUR_HOST \
  "cd /var/cicsts/bundles/javascript-bundle-1.0.0 && \
   chtag -t -c ISO8859-1 META-INF/cics.xml *.warbundle"
```
*(Replace /var/cicsts/bundles with the exact directory)*


---

## License & Third-Party Notices

Copyright © 2026 Russell Shaw.

GraalRS is licensed under the **Universal Permissive License (UPL), Version 1.0**. See the [LICENSE](LICENSE) file for full details.

This project bundles open-source components including **GraalJS / Truffle / Polyglot SDK / DAP** (UPL-1.0 / MIT), **ICU4J** (Unicode-3.0), and **XZ for Java** (0BSD). See the **Legal** screen in the web UI for full attributions.
