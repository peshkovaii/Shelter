package org.example.ui.command.impl;

import org.example.core.Adopter;
import org.example.service.ShelterService;
import org.example.ui.command.Command;

import java.util.Arrays;

public class AddAdopterCommand implements Command {
    private static final int REQUIRED_ARGUMENT_COUNT = 3;
    private final ShelterService service;

    public AddAdopterCommand(ShelterService service) {
        this.service = service;
    }

    @Override
    public void execute(String[] args) {
        if (args.length < REQUIRED_ARGUMENT_COUNT) {
            System.out.println("Использование: add adopter <ФИО> <телефон> <email>");
            return;
        }

        for (String arg : args) {
            if (arg == null || arg.isBlank()) {
                System.out.println("Аргументы не должны быть пустыми");
                return;
            }
        }

        String fullName = String.join(" ",
                Arrays.copyOfRange(args, 0, args.length - 2));

        String phone = args[args.length - 2];
        String email = args[args.length - 1];

        Adopter adopter = new Adopter(fullName, phone, email);

        service.addAdopter(adopter);
        System.out.println("Добавлено: " + adopter);
    }
}
