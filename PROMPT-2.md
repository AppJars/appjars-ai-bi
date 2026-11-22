I tested the application by hand. The results are in `specs/06-test-findings.md`.

1. Read `specs/06-test-findings.md` and `specs/STATUS.md`.
2. Use the `appjars-docs` MCP server for anything about Data Query parameters, value generators and
   dashboard widgets that you need for the fixes.
3. Fix the four findings. Keep the changes small.
4. Run `mvn -q -DskipTests package`, start the app with `mvn spring-boot:run`, check the log for
   errors, then stop it. Port 8080 may be busy: start it with `--server.port=8091` if so.
5. Add a row for spec 06 to `specs/STATUS.md` and update "Not done".
