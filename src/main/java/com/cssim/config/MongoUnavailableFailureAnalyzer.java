package com.cssim.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

import com.mongodb.MongoException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;

/**
 * Replaces the stack trace you get when MongoDB is not running with an explanation and the
 * command that fixes it.
 *
 * <p>Without this, a missing database produces a sixty-frame trace after a thirty-second
 * pause, which reads like a bug in the application rather than a service that was never
 * started. That is the first thing most people hit when setting the project up.
 *
 * <p>Registered in {@code META-INF/spring.factories}.
 */
public class MongoUnavailableFailureAnalyzer extends AbstractFailureAnalyzer<MongoException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, MongoException cause) {
        // Only connectivity problems get the friendly treatment. Anything else, such as an
        // authentication or permissions failure, keeps its original trace, which is the
        // more useful output in those cases.
        if (!(cause instanceof MongoTimeoutException || cause instanceof MongoSocketException)) {
            return null;
        }

        String description = """
                The application could not reach MongoDB, so it stopped during start-up.

                Every lab, question, and score lives in MongoDB, so the application cannot \
                run without it. It is a separate program that has to be running before you \
                start the application.""";

        String action = """
                Start MongoDB, then run the application again.

                  Windows   Open PowerShell as Administrator and run:
                                net start MongoDB

                  macOS     brew services start mongodb-community

                  Linux     sudo systemctl start mongod

                If that reports that the service does not exist, MongoDB is not installed \
                yet. SETUP.md in this project walks through installing it.

                Already running it somewhere else? Point the application at it with the \
                MONGODB_URI environment variable, for example:

                  MONGODB_URI=mongodb://localhost:27017/cssim""";

        return new FailureAnalysis(description, action, cause);
    }
}
