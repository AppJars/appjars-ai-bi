package com.example.bi.views;

import com.appjars.dataquery.flow.view.DashboardListView;
import com.appjars.dataquery.flow.view.QueryCategoryListView;
import com.appjars.dataquery.flow.view.QueryDefinitionListView;
import com.appjars.processmanager.flow.view.ProcessListView;
import com.appjars.usermanager.flow.view.AuthProvidersListView;
import com.appjars.usermanager.flow.view.AuthoritiesView;
import com.appjars.usermanager.flow.view.GroupsListView;
import com.appjars.usermanager.flow.view.ProfileView;
import com.appjars.usermanager.flow.view.RulesView;
import com.appjars.usermanager.flow.view.UsersListView;
import com.appjars.usermanager.flow.view.ViewsView;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

/**
 * The application shell: a drawer with the navigation and a header showing the current view title.
 * AppJar views render inside this layout because each {@code config/*Config} class points the
 * module's {@code RouteConfigurer} at it.
 */
@SuppressWarnings("serial")
// @Layout makes this the automatic parent of every route that does not opt out (LoginView does).
@Layout
// A parent layout needs its own access annotation. Without it, navigating to any view hosted in it
// fails at runtime with a parent-layout access error, even before any security rule is evaluated.
@PermitAll
public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private static final String APP_NAME = "Insights";

    private final AccessAnnotationChecker accessChecker;
    private final AuthenticationContext authenticationContext;
    private final H2 viewTitle = new H2();

    public MainLayout(AccessAnnotationChecker accessChecker, AuthenticationContext authenticationContext) {
        this.accessChecker = accessChecker;
        this.authenticationContext = authenticationContext;
        setPrimarySection(Section.DRAWER);
        addDrawerContent();
        addHeaderContent();
    }

    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Menu toggle");
        viewTitle.addClassName("view-title");
        addToNavbar(true, toggle, viewTitle);
    }

    private void addDrawerContent() {
        Span appName = new Span(APP_NAME);
        appName.addClassName("app-name");
        addToDrawer(new Header(appName), new Scroller(createNavigation()), createFooter());
    }

    private SideNav createNavigation() {
        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Home", HomeView.class, VaadinIcon.HOME.create()));

        // --- User Manager ---------------------------------------------------------------------
        // Routes are registered by User Manager's RouteConfigurer (see config/); only the menu entries
        // are declared here. Every view the module provides is listed, so nothing is hidden by
        // default: remove what your application does not need.
        if (canAccess(UsersListView.class) || canAccess(AuthoritiesView.class) || canAccess(GroupsListView.class) || canAccess(RulesView.class) || canAccess(ViewsView.class) || canAccess(AuthProvidersListView.class) || canAccess(ProfileView.class)) {
            SideNavItem userManagerSection = new SideNavItem("Security");
            userManagerSection.setPrefixComponent(VaadinIcon.SHIELD.create());
            if (canAccess(UsersListView.class)) {
                userManagerSection.addItem(new SideNavItem("Users", UsersListView.class, VaadinIcon.USER.create()));
            }
            if (canAccess(AuthoritiesView.class)) {
                userManagerSection.addItem(new SideNavItem("Roles", AuthoritiesView.class, VaadinIcon.KEY.create()));
            }
            if (canAccess(GroupsListView.class)) {
                userManagerSection.addItem(new SideNavItem("Groups", GroupsListView.class, VaadinIcon.USERS.create()));
            }
            if (canAccess(RulesView.class)) {
                userManagerSection.addItem(new SideNavItem("Rules", RulesView.class, VaadinIcon.LOCK.create()));
            }
            if (canAccess(ViewsView.class)) {
                userManagerSection.addItem(new SideNavItem("Views", ViewsView.class, VaadinIcon.EYE.create()));
            }
            if (canAccess(AuthProvidersListView.class)) {
                userManagerSection.addItem(new SideNavItem("Authentication Providers", AuthProvidersListView.class, VaadinIcon.SIGN_IN.create()));
            }
            if (canAccess(ProfileView.class)) {
                userManagerSection.addItem(new SideNavItem("My Profile", ProfileView.class, VaadinIcon.USER_CARD.create()));
            }
            nav.addItem(userManagerSection);
        }

        // --- Process Manager ---------------------------------------------------------------------
        // Routes are registered by Process Manager's RouteConfigurer (see config/); only the menu entries
        // are declared here. Every view the module provides is listed, so nothing is hidden by
        // default: remove what your application does not need.
        if (canAccess(ProcessListView.class)) {
            nav.addItem(new SideNavItem("Processes", ProcessListView.class, VaadinIcon.COGS.create()));
        }

        // --- Data Query ---------------------------------------------------------------------
        // Routes are registered by Data Query's RouteConfigurer (see config/); only the menu entries
        // are declared here. Every view the module provides is listed, so nothing is hidden by
        // default: remove what your application does not need.
        if (canAccess(QueryDefinitionListView.class) || canAccess(QueryCategoryListView.class) || canAccess(DashboardListView.class)) {
            SideNavItem dataQuerySection = new SideNavItem("Data Query");
            dataQuerySection.setPrefixComponent(VaadinIcon.DATABASE.create());
            if (canAccess(QueryDefinitionListView.class)) {
                dataQuerySection.addItem(new SideNavItem("Query Definitions", QueryDefinitionListView.class, VaadinIcon.TABLE.create()));
            }
            if (canAccess(QueryCategoryListView.class)) {
                dataQuerySection.addItem(new SideNavItem("Query Categories", QueryCategoryListView.class, VaadinIcon.TAGS.create()));
            }
            if (canAccess(DashboardListView.class)) {
                dataQuerySection.addItem(new SideNavItem("Dashboards", DashboardListView.class, VaadinIcon.DASHBOARD.create()));
            }
            nav.addItem(dataQuerySection);
        }
        return nav;
    }

    /** Whether the current user may open the view. Menu entries of AppJar views are guarded with it. */
    private boolean canAccess(Class<?> view) {
        return accessChecker.hasAccess(view);
    }

    /** For views that carry no access annotation and leave access control to the application. */
    private boolean isSignedIn() {
        return authenticationContext.isAuthenticated();
    }

    private Footer createFooter() {
        Footer footer = new Footer();
        footer.addClassName("drawer-footer");
        authenticationContext.getPrincipalName().ifPresentOrElse(name -> {
            Button signOut = new Button("Sign out", event -> authenticationContext.logout());
            signOut.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            footer.add(new Avatar(name), new Span(name), signOut);
        }, () -> footer.add(new Span("Not signed in")));
        return footer;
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
