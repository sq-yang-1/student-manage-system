package com.student.tools;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class BcryptCli {

    public static void main(String[] args) {
        if (args.length < 2) {
            printUsageAndExit();
        }

        PasswordEncoder encoder = new BCryptPasswordEncoder();
        String cmd = args[0];

        switch (cmd) {
            case "hash" -> {
                String plain = args[1];
                System.out.println(encoder.encode(plain));
            }
            case "verify" -> {
                if (args.length < 3) {
                    printUsageAndExit();
                }
                String plain = args[1];
                String hash = args[2];
                System.out.println(encoder.matches(plain, hash));
            }
            default -> printUsageAndExit();
        }
    }

    private static void printUsageAndExit() {
        System.err.println("""
                Usage:
                  java ... com.student.tools.BcryptCli hash <plainPassword>
                  java ... com.student.tools.BcryptCli verify <plainPassword> <bcryptHash>
                """);
        System.exit(1);
    }
}

