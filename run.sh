#!/usr/bin/env bash
# Runs the fixture under the published agent.
#   ./run.sh plain   class path of plain jars, plus the undeclared one (default)
#   ./run.sh boot    one executable jar with its libraries nested
#   ./run.sh once    like plain, but leaves right after the start
# NO_AGENT=1 runs the same thing bare. JAVA_OPTS is passed through.
set -euo pipefail
cd "$(dirname "$0")"

shape="${1:-plain}"
version="${AGENT_VERSION:-1.0.0}"
agent=".runtime/fluidattacks-agent-${version}.jar"
extra=".runtime/extra"

fetched() {
  mvn -q -B dependency:copy -Dartifact="$1" -DoutputDirectory="$2"
}

mkdir -p "${extra}"
[ -f "${agent}" ] || fetched "com.fluidattacks:fluidattacks-agent:${version}" .runtime
[ -f "${extra}/commons-collections-3.2.1.jar" ] \
  || fetched "commons-collections:commons-collections:3.2.1" "${extra}"
[ -f app/target/app-boot.jar ] || mvn -q -B -Pboot package

# a credential kept in .runtime/token (ignored by git) is picked up by itself
if [ -z "${FLUIDATTACKS_AGENT_TOKEN:-}${FLUIDATTACKS_AGENT_TOKEN_FILE:-}" ] \
  && [ -f .runtime/token ]; then
  export FLUIDATTACKS_AGENT_TOKEN_FILE="${PWD}/.runtime/token"
fi
export FLUIDATTACKS_AGENT_WORKLOAD="${FLUIDATTACKS_AGENT_WORKLOAD:-fixture-${shape}}"

attached=("-javaagent:${agent}")
if [ -n "${NO_AGENT:-}" ]; then
  attached=()
elif [ -z "${FLUIDATTACKS_AGENT_ROOT:-}" ]; then
  echo "FLUIDATTACKS_AGENT_ROOT is not set: the agent will start nothing" >&2
fi

# shellcheck disable=SC2086
case "${shape}" in
  plain | once)
    last=()
    [ "${shape}" = once ] && last=(--once)
    exec java ${attached[@]+"${attached[@]}"} ${JAVA_OPTS:-} \
      -cp "app/target/app.jar:app/target/lib/*:${extra}/*" fixture.Main ${last[@]+"${last[@]}"}
    ;;
  boot)
    exec java ${attached[@]+"${attached[@]}"} ${JAVA_OPTS:-} -jar app/target/app-boot.jar
    ;;
  *)
    echo "unknown shape: ${shape} (plain, boot, once)" >&2
    exit 2
    ;;
esac
