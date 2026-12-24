import hudson.model.BooleanParameterValue
import hudson.model.Cause
import hudson.model.CauseAction
import hudson.model.ParametersAction
import hudson.model.StringParameterValue
import jenkins.model.Jenkins

def log = new File(Jenkins.get().rootDir, 'bigid-init.log')
def write = { String msg ->
  log << "${new Date()} ${msg}\n"
  println msg
}

try {
  def jenkins = Jenkins.get()
  def job = jenkins.getItem('bigid')
  if (job == null) {
    write('BIGID Jenkins job is not loaded yet')
    return
  }

  write("Loaded job ${job.class.name} building=${job.isBuilding()} inQueue=${job.isInQueue()}")

  def marker = new File(jenkins.rootDir, 'bigid-scm-build-requested')
  def remoteSha = 'unknown'
  try {
    remoteSha = new URL('https://api.github.com/repos/satishlabs/TheBigid/commits/master').text
    remoteSha = remoteSha.contains('"sha"') ? remoteSha.split('"sha"\\s*:\\s*"')[1].take(40) : 'unknown'
  } catch (Exception err) {
    write("git ls-remote failed: ${err}")
  }

  if (marker.exists() && marker.text.trim() == remoteSha) {
    write("BIGID already queued a build for ${remoteSha}")
    return
  }

  if (job.isBuilding() || job.isInQueue()) {
    write('BIGID job is already running or queued')
    return
  }

  def params = new ParametersAction(
    new StringParameterValue('DEPLOY_ENV', 'auto'),
    new BooleanParameterValue('PUSH_IMAGES', true)
  )
  def queued = job.scheduleBuild2(0, new CauseAction(new Cause.UserIdCause()), params)
  marker.text = remoteSha ?: 'queued'
  write("Queued BIGID Jenkins build for ${remoteSha}: ${queued}")
} catch (Throwable err) {
  write("BIGID init failed: ${err}")
  err.printStackTrace()
}
