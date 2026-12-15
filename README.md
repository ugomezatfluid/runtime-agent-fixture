# runtime-agent-fixture

A small Java workload whose every dependency has a known answer, to check what
the Fluid Attacks runtime agent (`com.fluidattacks:fluidattacks-agent`) reports
and how the platform joins it with what this repository declares.

The dependencies are old on purpose: several carry published advisories, so a
vulnerable package shows up both in use and unused. Nothing here handles
untrusted input. Do not copy these versions anywhere.

## The cases

| # | Package | Declared in `app/pom.xml` | What the workload does | Expected from the agent |
|---|---------|---------------------------|------------------------|-------------------------|
| 1 | `commons-text` 1.9 (and its `commons-lang3` 3.11) | yes | runs at start | listed exact, imported, executed |
| 2 | `jackson-databind` 2.13.0 (and `jackson-core`) | yes | loads one class, never initialises it | listed exact, imported, not executed |
| 2b | `jackson-annotations` 2.13.0 | transitive | nothing | listed only |
| 3 | `snakeyaml` 1.30 | yes | nothing | listed only |
| 4 | `gson` 2.8.5 | yes | runs only when `/lazy` is asked for | listed at once; imported and executed in a later window |
| 5 | `spring-core` 5.3.17 (and `spring-jcl`) | yes | runs at start | no `pom.properties` in the jar: listed by file name with its hash, named by the platform |
| 6 | `homemade` 1.0.0 (built here) | yes | runs at start | no coordinates and a hash no registry knows: stays unknown |
| 7 | `commons-collections` 3.2.1 | **no** | runs at start, reached by name | listed exact, imported, executed; undeclared in the repository |

## Run it

Needs a JDK 17 or later and Maven on the path.

```sh
mvn -B -Pboot package

export FLUIDATTACKS_AGENT_ROOT=<nickname of this repository's root>
mkdir -p .runtime && cat > .runtime/token   # paste the credential, then Ctrl-D
chmod 400 .runtime/token

./run.sh plain   # class path of plain jars; all eight rows
./run.sh boot    # one executable jar, libraries nested; case 7 is absent
./run.sh once    # leaves right after the start: only the parting report
```

`.runtime/` is ignored by git. The script downloads the agent and the undeclared
jar there, and picks `.runtime/token` up as `FLUIDATTACKS_AGENT_TOKEN_FILE`.

While it serves (port `PORT`, 8080 by default):

- `curl localhost:8080/` repeats what the start did.
- `curl localhost:8080/lazy` runs case 4.
- `curl localhost:8080/exit` leaves in order, so the agent sends its last report.

The agent delivers once a minute, so let `plain` and `boot` run a few minutes.

## Legs worth running

| Leg | How | What to look at |
|-----|-----|-----------------|
| Bare | `NO_AGENT=1 ./run.sh once` | the reference output |
| No credential | no token, no variables | same output, nothing delivered |
| Switched off | `FLUIDATTACKS_AGENT=off ./run.sh once` | same output, nothing delivered |
| Wrong credential | any other text in `.runtime/token` | same output, nothing accepted |
| No network | run offline | same output, start-up not slower |
| Late use | `plain`, wait two minutes, then `/lazy` | case 4 arrives in a later window |
| Short-lived | `./run.sh once` | the parting report alone carries everything |
| Nested jar | `./run.sh boot` | libraries are listed, never the outer jar |
| Two workloads | `FLUIDATTACKS_AGENT_WORKLOAD=a` and `=b` | both filed under the same root |
| Alpine | see the `Dockerfile` | the same rows on musl |

To read a report on the wire without the platform, put a TLS-intercepting proxy
in front and pass its settings through `JAVA_OPTS` (`-Dhttps.proxyHost`,
`-Dhttps.proxyPort`, `-Djavax.net.ssl.trustStore`).
