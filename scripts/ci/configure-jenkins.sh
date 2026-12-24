#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JENKINS_HOME="${JENKINS_HOME:-$HOME/.jenkins}"
JOB_DIR="$JENKINS_HOME/jobs/bigid"

mkdir -p "$JOB_DIR" "$JENKINS_HOME/init.groovy.d"
cp "$ROOT/deploy/ci/jenkins/bigid-job.xml" "$JOB_DIR/config.xml"
cp "$ROOT/deploy/ci/jenkins/init-bigid-job.groovy" "$JENKINS_HOME/init.groovy.d/init-bigid-job.groovy"

echo "Jenkins job now checks out https://github.com/satishlabs/TheBigid.git"
echo "Restart Jenkins so the SCM pipeline and GitHub polling take effect."
