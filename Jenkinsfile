/*
  WHAT: Jenkinsfile defines the entire CI/CD pipeline as code.
  WHY:  Pipeline-as-code means the build process is versioned in Git — no manual Jenkins setup.
  HOW:  Jenkins reads this file from your repo and executes each stage in order.

  KEY CONCEPT — Declarative Pipeline:
    Definition: A structured way to write Jenkins pipelines using "pipeline { stages { ... } }" syntax.
    Purpose: Easier to read and maintain than the older Scripted pipeline syntax.
    agent any = "Run on any available Jenkins agent (machine)."
*/
pipeline {

	// WHAT: agent any = use any available Jenkins build node to run this pipeline.
	// WHY:  If you have multiple Jenkins agents, Jenkins picks a free one automatically.
	agent any

	// WHAT: Environment variables available to all stages in this pipeline.
	// WHY:  Centralizes config — change browser or env here, all stages pick it up.
	environment {
		BROWSER = 'chrome'
		ENV     = 'qa'
	}

	stages {

		// ================================================================
		// STAGE 1: CHECKOUT
		// WHAT: Clones your GitHub repository onto the Jenkins build machine.
		// WHY:  Jenkins needs the source code before it can build or test anything.
		// ================================================================
		stage('Checkout Code') {
			steps {
				// WHAT: git step clones the repo. credentialsId references stored GitHub token.
				// WHY:  Private repos need authentication — credentials are stored in Jenkins securely.
				git branch: 'main',
				credentialsId: 'github-credentials',
				url: 'https://github.com/YOUR_USERNAME/YOUR_REPO_NAME.git'
			}
		}

		// ================================================================
		// STAGE 2: BUILD
		// WHAT: Compiles all Java source files and downloads Maven dependencies.
		// WHY:  Compilation errors fail here — catching them before test run saves time.
		// ================================================================
		stage('Build') {
			steps {
				// WHAT: "mvn clean compile" deletes old build artifacts then recompiles everything.
				// WHY:  "clean" prevents stale .class files from causing false test passes.
				sh 'mvn clean compile -q'
			}
		}

		// ================================================================
		// STAGE 3: TEST
		// WHAT: Runs all @Test methods defined in testng.xml.
		// WHY:  This is the core stage — executes the automation suite against Swiggy.
		// ================================================================
		stage('Run Tests') {
			steps {
				// WHAT: -Denv and -Dbrowser pass as JVM system properties to override data.properties.
				// WHY:  Allows running different environments from Jenkins without code changes.
				// -Dmaven.test.failure.ignore=true: continues pipeline even if tests fail
				//   so the next stage (report) still runs and captures results.
				sh "mvn test -Denv=${ENV} -Dbrowser=${BROWSER} -Dmaven.test.failure.ignore=true"
			}
		}

		// ================================================================
		// STAGE 4: ALLURE REPORT
		// WHAT: Generates the interactive HTML Allure report from JSON test results.
		// WHY:  Raw JSON in target/allure-results is not human-readable — this makes it a report.
		// ================================================================
		stage('Generate Allure Report') {
			steps {
				// WHAT: allure:report reads target/allure-results/ and writes target/site/allure-maven-plugin/
				// WHY:  The HTML report is what the team reviews after a CI run.
				sh 'mvn allure:report'
			}
		}
	}

	// ================================================================
	// POST — runs after all stages complete (regardless of pass/fail)
	// WHAT: Post block handles cleanup and notifications after pipeline finishes.
	// WHY:  Always archive results even if tests fail — evidence is needed for debugging.
	// ================================================================
	post {

		always {
			// WHAT: Archives test result XMLs so Jenkins can display a pass/fail trend graph.
			// WHY:  Without this, Jenkins can't show the test results dashboard over time.
			junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true

			// WHAT: Archives the screenshots folder so they can be downloaded from Jenkins.
			// WHY:  Failure screenshots are the most useful debug artifact from a CI run.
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