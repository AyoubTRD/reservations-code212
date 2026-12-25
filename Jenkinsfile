pipeline {
    agent any

    options {
        skipDefaultCheckout()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*.xml'
                }
                success {
                    recordCoverage(
                        tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                        qualityGates: [
                            [metric: 'LINE', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE'],
                            [metric: 'BRANCH', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE']
                        ]
                    )
                }
            }
        }
    }
}
