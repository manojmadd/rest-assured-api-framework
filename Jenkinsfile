// Declarative pipeline for a Jenkins agent with JDK 21 and Maven (or the wrapper) available.
// Parameters pick the suite and API build; a weekday timer runs the full regression.
pipeline {
  agent any

  options {
    timestamps()
    buildDiscarder(logRotator(numToKeepStr: '30'))
    timeout(time: 40, unit: 'MINUTES')
  }

  triggers {
    cron('H 2 * * 1-5')
  }

  parameters {
    choice(name: 'SUITE', choices: ['smoke', 'regression', 'payments', 'contract', 'mock', 'bdd', 'karate'],
        description: 'TestNG suite XML to run')
    choice(name: 'TARGET', choices: ['main', 'with-bugs'], description: 'API build under test')
    choice(name: 'ENV', choices: ['qa', 'dev', 'prod'], description: 'Config file')
    string(name: 'RETRY', defaultValue: '1', description: 'Retries per failed test')
  }

  environment {
    MAVEN_OPTS = '-Dmaven.repo.local=.m2'
  }

  stages {
    stage('Static checks') {
      steps {
        script { mvnw('-q -DskipTests verify') }
      }
    }
    stage('API tests') {
      steps {
        script {
          def timer = currentBuild.getBuildCauses('hudson.triggers.TimerTrigger$TimerTriggerCause')
          def suite = timer ? 'regression' : params.SUITE
          mvnw("verify -Dsuite=${suite} -Denv=${params.ENV} -Dtarget=${params.TARGET} -Dretry=${params.RETRY}")
        }
      }
    }
  }

  post {
    always {
      junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
      archiveArtifacts artifacts: 'target/reports/**, logs/**', allowEmptyArchive: true
      publishHTML(target: [
        reportDir: 'target/reports', reportFiles: 'extent-*.html', reportName: 'Extent report',
        keepAll: true, alwaysLinkToLastBuild: true, allowMissing: true
      ])
    }
  }
}

def mvnw(String args) {
  if (isUnix()) {
    sh "./mvnw -B ${args}"
  } else {
    bat "mvnw.cmd -B ${args}"
  }
}
