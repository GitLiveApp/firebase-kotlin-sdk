// The flow talks to the emulators for well over Mocha's default two seconds, and the SDK can go quiet while it reconnects.
config.set({
    browserNoActivityTimeout: 180000,
    client: {
        mocha: {
            timeout: 180000
        }
    },
});
