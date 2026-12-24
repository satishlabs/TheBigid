pipeline {
  agent any

  options {
    timestamps()
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '20'))
  }

  triggers {
    pollSCM('* * * * *')
  }

  parameters {
    choice(name: 'DEPLOY_ENV', choices: ['auto', 'dev', 'staging', 'production', 'none'], description: 'dev deploys automatically. staging and production wait for approval.')
    booleanParam(name: 'PUSH_IMAGES', defaultValue: true, description: 'Push images to Docker Hub prasadsatish06/thebigid')
  }

  environment {
    IMAGE_TAG = "${env.GIT_COMMIT ? env.GIT_COMMIT.take(8) : 'local'}"
    IMAGE_REGISTRY = 'prasadsatish06/thebigid'
    PUSH_IMAGES = "${params.PUSH_IMAGES}"
    JAVA_HOME = '/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home'
    PATH = "/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home/bin:/opt/homebrew/bin:/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin"
    GITHUB_REPO = 'https://github.com/satishlabs/TheBigid.git'
  }

  stages {
    stage('Checkout') {
      steps {
        script {
          def localDir = '/Users/satishprasad/Developer/projects/TheBigid'
          try {
            checkout scm
          } catch (err) {
            echo "GitHub SCM checkout was not available: ${err}"
            checkout([
              $class: 'GitSCM',
              branches: [[name: '*/master']],
              userRemoteConfigs: [[url: env.GITHUB_REPO]]
            ])
          }
          if (fileExists('scripts/ci/test.sh')) {
            env.BIGID_DIR = '.'
          } else if (fileExists("${localDir}/scripts/ci/test.sh")) {
            env.BIGID_DIR = localDir
          } else {
            checkout scm
            env.BIGID_DIR = '.'
          }
          dir(env.BIGID_DIR) {
            env.BRANCH = sh(script: 'git rev-parse --abbrev-ref HEAD || echo master', returnStdout: true).trim()
            env.GIT_COMMIT = sh(script: 'git rev-parse HEAD || echo local', returnStdout: true).trim()
            env.IMAGE_TAG = env.GIT_COMMIT == 'local' ? 'local' : env.GIT_COMMIT.take(8)
          }
          env.DEPLOY_ENV = params.DEPLOY_ENV ?: 'auto'
          env.PUSH_IMAGES = "${params.PUSH_IMAGES ?: true}"
        }
      }
    }

    stage('Test') {
      steps {
        dir(env.BIGID_DIR) {
          sh 'chmod +x scripts/ci/*.sh scripts/package.sh scripts/db.sh'
          sh './scripts/ci/test.sh'
        }
      }
    }

    stage('Package') {
      steps {
        dir(env.BIGID_DIR) {
          sh './scripts/package.sh'
          archiveArtifacts artifacts: 'dist/*.tar.gz', fingerprint: true
        }
      }
    }

    stage('Docker images') {
      steps {
        dir(env.BIGID_DIR) {
          sh './scripts/ci/build-images.sh'
        }
      }
    }

    stage('Push Docker Hub') {
      when {
        expression { return env.PUSH_IMAGES == 'true' }
      }
      steps {
        dir(env.BIGID_DIR) {
          sh '''
            for service in gateway identity content social notification frontend; do
              docker push "${IMAGE_REGISTRY}:${service}-${IMAGE_TAG}"
              docker push "${IMAGE_REGISTRY}:${service}-latest"
            done
          '''
        }
      }
    }

    stage('Deploy dev') {
      when {
        expression {
          return env.DEPLOY_ENV == 'dev' || (env.DEPLOY_ENV == 'auto' && env.BRANCH in ['master', 'main', 'HEAD'])
        }
      }
      steps {
        dir(env.BIGID_DIR) {
          sh './scripts/ci/deploy-compose.sh'
        }
      }
    }

    stage('Approve staging') {
      when {
        expression {
          return env.DEPLOY_ENV == 'staging' || env.DEPLOY_ENV == 'production' || env.DEPLOY_ENV == 'auto'
        }
      }
      steps {
        timeout(time: 24, unit: 'HOURS') {
          input message: 'Deploy BIGID to staging (Kubernetes)?', ok: 'Approve staging'
        }
      }
    }

    stage('Deploy staging') {
      when {
        expression {
          return env.DEPLOY_ENV == 'staging' || env.DEPLOY_ENV == 'production' || env.DEPLOY_ENV == 'auto'
        }
      }
      steps {
        dir(env.BIGID_DIR) {
          sh './scripts/ci/deploy-k8s.sh'
        }
      }
    }

    stage('Approve production') {
      when {
        expression {
          return env.DEPLOY_ENV == 'production' || env.DEPLOY_ENV == 'auto'
        }
      }
      steps {
        timeout(time: 24, unit: 'HOURS') {
          input message: 'Promote the staging build to production?', ok: 'Approve production'
        }
      }
    }

    stage('Deploy production') {
      when {
        expression {
          return env.DEPLOY_ENV == 'production' || env.DEPLOY_ENV == 'auto'
        }
      }
      steps {
        dir(env.BIGID_DIR) {
          sh './scripts/ci/deploy-k8s.sh'
        }
      }
    }
  }

  post {
    success {
      echo "BIGID pipeline succeeded for ${env.IMAGE_REGISTRY} tag ${env.IMAGE_TAG}"
    }
    failure {
      echo 'BIGID pipeline failed'
    }
  }
}
