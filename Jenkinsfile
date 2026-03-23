/*
  WHAT: Jenkinsfile defines the entire CI/CD pipeline as code.
  WHY:  Pipeline-as-code means the build process is versioned in Git — no manual Jenkins setup.
  HOW:  Jenkins reads this file from your repo and executes each stage in order.

  KEY CONCEPT — Declarative Pipeline:
    Definition: A structured way to write Jenkins pipelines using "pipeline { stages { ... } }" syntax.
    Purpose: Easier to read and maintain than the older Scripted pipeline syntax.
*/
pipeline {

	// WHAT: agent any = use any available Jenkins build node to run this pipeline.
	agent any

	// WHAT: Environment variables available to all stages in this pipeline.
	environment {
		BROWSER = 'chrome'
		ENV     = 'qa'
	}

	stages {

		// ================================================================
		// STAGE 1: CHECKOUT
		// WHAT: Clones your GitHub repository onto the Jenkins build machine.
		stage('Checkout Code') {
			steps {
				// WHAT: git step clones the repo. credentialsId references stored GitHub token.
				git branch: 'main',
				//credentialsId: 'github-credentials', // Make sure you add PAT in Jenkins Credentials
				url: 'https://github.com/raziqpasha/swiggy-automation.git'
			}
		}

		// ================================================================
		// STAGE 2: BUILD
		// WHAT: Compiles all Java source files and downloads Maven dependencies.
		stage('Build') {
			steps {
				// WHAT: "mvn clean compile" deletes old build artifacts then recompiles everything.
				// Windows agent uses 'bat' instead of 'sh'
				bat 'mvn clean compile -q'
			}
		}

		// ================================================================
		// STAGE 3: TEST
		// WHAT: Runs all @Test methods defined in testng.xml.
		stage('Run Tests') {
			steps {
				// WHAT: Pass environment variables to Maven
				bat "mvn test -Denv=%ENV% -Dbrowser=%BROWSER% -Dmaven.test.failure.ignore=true"
			}
		}

		// ================================================================
		// STAGE 4: ALLURE REPORT
		// WHAT: Generates the interactive HTML Allure report from JSON test results.
		stage('Generate Allure Report') {
			steps {
				bat 'mvn allure:report'
			}
		}
	}

	// ================================================================
	// POST — runs after all stages complete (regardless of pass/fail)
	post {

		always {
			// WHAT: Archives test result XMLs so Jenkins can display a pass/fail trend graph.
			junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true

			// WHAT: Archives the screenshots folder so they can be downloaded from Jenkins.
			archiveArtifacts artifacts: 'failure_screenshots/**/*.png', allowEmptyArchive: true

			// WHAT: Archives the Allure HTML report folder for download from Jenkins.
			archiveArtifacts artifacts: 'target/site/allure-maven-plugin/**', allowEmptyArchive: true

			// WHAT: Archives rolling log files for post-run debugging.
			archiveArtifacts artifacts: 'logs/**/*.log', allowEmptyArchive: true
		}

		success {
			echo 'Pipeline PASSED — All tests passed successfully.'
		}

		failure {
			echo 'Pipeline FAILED — Check Allure report and failure_screenshots.'
		}
	}
}