package com.example.bi.views;

import com.appjars.dataquery.flow.view.DashboardListView;
import com.appjars.dataquery.flow.view.QueryCategoryListView;
import com.appjars.dataquery.flow.view.QueryDefinitionListView;
import com.appjars.processmanager.flow.view.ProcessListView;
import com.appjars.usermanager.flow.view.AuthoritiesView;
import com.appjars.usermanager.flow.view.GroupsListView;
import com.appjars.usermanager.flow.view.ProfileView;
import com.appjars.usermanager.flow.view.RulesView;
import com.appjars.usermanager.flow.view.UsersListView;
import com.appjars.usermanager.model.AuthorityDto;
import com.example.bi.Insights;
import com.example.bi.security.CurrentUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The application shell: a light sidebar with the navigation and a white top bar with the current
 * view title and the user menu. AppJar views render inside this layout because each
 * {@code config/*Config} class points the module's {@code RouteConfigurer} at it.
 *
 * <p>Admin entries are shown only when User Manager's access rules let the user open them (see
 * {@code AccessRulesSeeder}); the routes of the entries removed from the menu stay registered.
 */
@SuppressWarnings("serial")
// @Layout makes this the automatic parent of every route that does not opt out (LoginView does).
@Layout
// A parent layout needs its own access annotation. Without it, navigating to any view hosted in it
// fails at runtime with a parent-layout access error, even before any security rule is evaluated.
@PermitAll
public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private static final String APP_NAME = "Insights";

    private final AuthenticationContext authenticationContext;
    private final CurrentUser currentUser;
    private final H1 viewTitle = new H1();

    public MainLayout(AuthenticationContext authenticationContext, CurrentUser currentUser) {
        this.authenticationContext = authenticationContext;
        this.currentUser = currentUser;
        setPrimarySection(Section.DRAWER);
        addDrawerContent();
        addHeaderContent();
    }

    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Menu toggle");
        viewTitle.addClassName("view-title");

        Div spacer = new Div();
        spacer.addClassName("navbar-spacer");

        addToNavbar(true, toggle, viewTitle, spacer, createUserMenu());
    }

    private Component createUserMenu() {
        if (!authenticationContext.isAuthenticated()) {
            return new Span();
        }
        Avatar avatar = new Avatar(currentUser.fullName());
        avatar.addClassName("user-avatar");

        MenuBar menuBar = new MenuBar();
        menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
        menuBar.addClassName("user-menu");
        MenuItem root = menuBar.addItem(avatar);
        root.setAriaLabel("User menu");
        SubMenu sub = root.getSubMenu();
        Span who = new Span(currentUser.fullName());
        who.addClassName("user-menu-name");
        sub.addItem(who).setEnabled(false);
        sub.addItem("Account settings", e -> getUI().ifPresent(ui -> ui.navigate(ProfileView.class)));
        sub.addItem("Sign out", e -> authenticationContext.logout());
        return menuBar;
    }

    private void addDrawerContent() {
        Span appName = new Span(APP_NAME);
        appName.addClassName("app-name");
        Div navigation = new Div();
        navigation.addClassName("app-nav");
        navigation.add(createMainNavigation());
        SideNav admin = createAdminNavigation();
        if (admin != null) {
            navigation.add(admin);
        }
        addToDrawer(new Header(appName), new Scroller(navigation));
    }

    private SideNav createMainNavigation() {
        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Home", HomeView.class, VaadinIcon.HOME_O.create()));
        nav.addItem(new SideNavItem(Insights.DASHBOARD_TITLE, Insights.DASHBOARD_ROUTE,
                VaadinIcon.DASHBOARD.create()));
        nav.addItem(new SideNavItem("Questions", QuestionsView.class, VaadinIcon.QUESTION_CIRCLE_O.create()));
        return nav;
    }

    /** The Admin section, or null when the user may open none of its views. */
    private SideNav createAdminNavigation() {
        Set<AuthorityDto> authorities = currentUser.authorities();
        List<SideNavItem> items = new ArrayList<>();
        addIfAllowed(items, authorities, "data-query/admin/queries",
                new SideNavItem("Query definitions", QueryDefinitionListView.class, VaadinIcon.TABLE.create()));
        addIfAllowed(items, authorities, "data-query/admin/categories",
                new SideNavItem("Categories", QueryCategoryListView.class, VaadinIcon.TAGS.create()));
        addIfAllowed(items, authorities, "data-query/admin/dashboards",
                new SideNavItem("Dashboards", DashboardListView.class, VaadinIcon.GRID_BIG_O.create()));
        addIfAllowed(items, authorities, Insights.PROCESSES_ROUTE,
                new SideNavItem("Scheduled reports", ProcessListView.class, VaadinIcon.CLOCK.create()));
        addIfAllowed(items, authorities, "um/users",
                new SideNavItem("Users", UsersListView.class, VaadinIcon.USER.create()));
        addIfAllowed(items, authorities, "um/roles",
                new SideNavItem("Roles", AuthoritiesView.class, VaadinIcon.KEY_O.create()));
        addIfAllowed(items, authorities, "um/groups",
                new SideNavItem("Groups", GroupsListView.class, VaadinIcon.USERS.create()));
        addIfAllowed(items, authorities, "um/access-rules",
                new SideNavItem("Access rules", RulesView.class, VaadinIcon.LOCK.create()));
        if (items.isEmpty()) {
            return null;
        }
        SideNav nav = new SideNav("Admin");
        nav.addClassName("admin-nav");
        items.forEach(nav::addItem);
        return nav;
    }

    private void addIfAllowed(List<SideNavItem> items, Set<AuthorityDto> authorities, String route,
            SideNavItem item) {
        if (currentUser.canAccess(route, authorities)) {
            items.add(item);
        }
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        viewTitle.setText(currentPageTitle());
    }

    private String currentPageTitle() {
        if (getContent() instanceof HasDynamicTitle dynamic) {
            return dynamic.getPageTitle();
        }
        PageTitle title = getContent().getClass().getAnnotation(PageTitle.class);
        return title == null ? APP_NAME : title.value();
    }
}
