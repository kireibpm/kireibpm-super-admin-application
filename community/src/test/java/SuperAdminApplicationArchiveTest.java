import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class SuperAdminApplicationArchiveTest {
    private static final String DESCRIPTOR = "bonita-super-admin-application.xml";
    private static final Map<String, String> PAGES = Map.ofEntries(
            Map.entry("platform-maintenance", "custompage_platformMaintenanceBonita"),
            Map.entry("admin-user-details", "custompage_adminUserDetailsBonita"),
            Map.entry("application-list", "custompage_adminApplicationListBonita"),
            Map.entry("admin-application-details", "custompage_adminApplicationDetailsBonita"),
            Map.entry("bdm", "custompage_adminBDMBonita"),
            Map.entry("user-list", "custompage_adminUserListBonita"),
            Map.entry("group-list", "custompage_adminGroupListBonita"),
            Map.entry("role-list", "custompage_adminRoleListBonita"),
            Map.entry("profile-list", "custompage_adminProfileListBonita"),
            Map.entry("install-export-organization", "custompage_adminInstallExportOrganizationBonita"),
            Map.entry("resource-list", "custompage_adminResourceListBonita"));

    public static void main(String[] args) throws Exception {
        Path target = Path.of(args[0]);
        String base = args[1];
        check(target.resolve(base + "-application.zip"), "applications/" + DESCRIPTOR, "superAdminAppBonita");
        check(target.resolve(base + "-descriptor.zip"), DESCRIPTOR, "superAdminAppBonita");
        check(target.resolve(base + ".bos"), base + "/applications/" + DESCRIPTOR, "superAdminApp");
        System.out.println("SuperAdminApplicationArchiveTest: 3 archive descriptors passed");
    }

    private static void check(Path file, String entry, String token) throws Exception {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            var descriptor = zip.getEntry(entry);
            if (descriptor == null) {
                throw new AssertionError("Missing " + entry + " in " + file);
            }
            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            try (InputStream input = zip.getInputStream(descriptor)) {
                var document = factory.newDocumentBuilder().parse(input);
                NodeList applications = document.getElementsByTagNameNS("*", "application");
                equal(1, applications.getLength(), file + " application count");
                Element application = (Element) applications.item(0);
                equal(token, application.getAttribute("token"), file + " token");
                equal("_BONITA_INTERNAL_PROFILE_SUPER_ADMIN", application.getAttribute("profile"), file + " profile");
                equal("custompage_layoutBonita", application.getAttribute("layout"), file + " layout");
                equal("custompage_themeBonita", application.getAttribute("theme"), file + " theme");
                equal("platform-maintenance", application.getAttribute("homePage"), file + " home token");
                NodeList pages = document.getElementsByTagNameNS("*", "applicationPage");
                equal(PAGES.size(), pages.getLength(), file + " page count");
                var remaining = new HashMap<>(PAGES);
                for (int i = 0; i < pages.getLength(); i++) {
                    Element page = (Element) pages.item(i);
                    String pageToken = page.getAttribute("token");
                    String expected = remaining.remove(pageToken);
                    if (expected == null) {
                        throw new AssertionError(file + " unexpected or duplicated token " + pageToken);
                    }
                    equal(expected, page.getAttribute("customPage"), file + " page " + pageToken);
                }
                equal(0, remaining.size(), file + " missing pages");
            }
        }
    }

    private static void equal(Object expected, Object actual, String label) {
        if (!expected.equals(actual)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
    }
}
