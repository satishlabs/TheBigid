pipeline {
  agent any

  options {
    timestamps()
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '20'))
  }

  triggers {
    pollSCM('H/5 * * * *')
  }

  parameters {
    choice(name: 'DEPLOY_TARGET', choices: ['auto', 'compose', 'k8s', 'none'], description: 'Where to deploy after a successful build')
    booleanParam(name: 'PUSH_IMAGES', defaultValue: true, description: 'Push images to Docker Hub prasadsatish06')
  }

  environment {
    IMAGE_TAG = "${env.GIT_COMMIT ? env.GIT_COMMIT.take(8) : 'local'}"
    IMAGE_REGISTRY = 'prasadsatish06'
    PUSH_IMAGES = "${params.PUSH_IMAGES}"
    JAVA_HOME = '/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home'
    PATH = "/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home/bin:/opt/homebrew/bin:/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin"
    GITHUB_REPO = 'https://github.com/satishlabs/TheBigid.git'
  }

  stages {
    stage('Checkout') {
      steps {
        checkout scm
        script {
          env.BRANCH = sh(script: 'git rev-parse --abbrev-ref HEAD || echo master', returnStdout: true).trim()
          env.GIT_COMMIT = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
          env.IMAGE_TAG = env.GIT_COMMIT.take(8)
          env.DEPLOY_TARGET = params.DEPLOY_TARGET ?: 'auto'
          env.PUSH_IMAGES = "${params.PUSH_IMAGES ?: true}"
        }
      }
    }

    stage('Test') {
      steps {
        sh 'chmod +x scripts/ci/*.sh scripts/package.sh scripts/db.sh'
        sh './scripts/ci/test.sh'
      }
    }

    stage('Package') {
      steps {
        sh './scripts/package.sh'
        archiveArtifacts artifacts: 'dist/*.tar.gz', fingerprint: true
      }
    }

    stage('Docker images') {
      steps {
        sh './scripts/ci/build-images.sh'
      }
    }

    stage('Push Docker Hub') {
      when {
        expression { return env.PUSH_IMAGES == 'true' }
      }
      steps {
        sh '''
          for service in gateway identity content social notification frontend; do
            docker push "${IMAGE_REGISTRY}/bigid-${service}:${IMAGE_TAG}"
            docker tag "${IMAGE_REGISTRY}/bigid-${service}:${IMAGE_TAG}" "${IMAGE_REGISTRY}/bigid-${service}:latest"
            docker push "${IMAGE_REGISTRY}/bigid-${service}:latest"
          done
        '''
      }
    }

    stage('Deploy Compose') {
      when {
        expression {
          return env.DEPLOY_TARGET == 'compose' || (env.DEPLOY_TARGET == 'auto' && env.BRANCH in ['master', 'main', 'HEAD'])
        }
      }
      steps {
        sh './scripts/ci/deploy-compose.sh'
      }
    }

    stage('Deploy Kubernetes') {
      when {
        expression {
          if (env.DEPLOY_TARGET == 'none' || env.DEPLOY_TARGET == 'compose') {
            return false
          }
          if (env.DEPLOY_TARGET == 'k8s') {
            return true
          }
          return sh(script: 'kubectl cluster-info --request-timeout=8s', returnStatus: true) == 0
        }
      }
      steps {
        sh './scripts/ci/deploy-k8s.sh'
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
