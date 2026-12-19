package drinkadvisor;

import org.kie.api.KieServices;
import org.kie.api.builder.Message;
import org.kie.api.builder.Results;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;

import drinkadvisor.ui.GuiBridge;

public final class Main {

    private Main() { }

    public static void main(String[] args) throws Exception {
        KieContainer container = KieServices.Factory.get().getKieClasspathContainer();
        Results results = container.verify();
        if (results.hasMessages(Message.Level.ERROR)) {
            System.err.println(results.getMessages(Message.Level.ERROR));
            System.exit(1);
        }

        GuiBridge gui = new GuiBridge();
        boolean again;
        do {
            gui.reset();
            KieSession session = container.newKieSession();
            try {
                session.setGlobal("gui", gui);
                session.fireAllRules();
            } finally {
                session.dispose();
            }
            again = gui.finish();
        } while (again);

        gui.close();
        System.exit(0);
    }
}