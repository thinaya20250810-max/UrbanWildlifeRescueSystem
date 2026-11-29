package rescue;

import rescue.exceptions.RescueException;
import rescue.service.FileManager;
import rescue.service.IncidentManager;
import rescue.ui.ConsoleUI;

/**
 * Starts the Urban Wildlife Rescue Coordination System.
 * Usage:  java -cp out rescue.Main [data-folder]      (default folder: data)
 */
public class Main {

    public static void main(String[] args) {
        String folder = (args.length > 0) ? args[0] : "data";

        FileManager fileManager = new FileManager(folder + "/incidents.csv", folder + "/teams.csv");
        IncidentManager manager = new IncidentManager(fileManager);

        try {
            manager.loadData();
        } catch (RescueException e) {
            // Stop here: carrying on with empty data could overwrite the real files.
            System.out.println("The data files could not be loaded:");
            System.out.println("  " + e.getMessage());
            System.out.println("Please fix the file and start the program again.");
            return;
        }

        new ConsoleUI(manager).run();
    }
}