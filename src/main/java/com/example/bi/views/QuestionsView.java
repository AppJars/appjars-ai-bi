package com.example.bi.views;

import com.appjars.dataquery.model.QueryDefinitionDto;
import com.appjars.dataquery.service.QueryDefinitionService;
import com.example.bi.Insights;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The saved questions: every enabled Data Query definition a user can open (intermediate chain
 * steps excluded), grouped by category. Each card opens Data Query's report view.
 */
@SuppressWarnings("serial")
@Route("questions")
@PageTitle("Questions")
@PermitAll
public class QuestionsView extends VerticalLayout {

    private static final String NO_CATEGORY = "Other";

    public QuestionsView(QueryDefinitionService queryDefinitionService) {
        addClassName("page");
        setPadding(false);
        setSpacing(false);

        List<QueryDefinitionDto> questions = queryDefinitionService.findAllEnabled().stream()
                .filter(q -> !Boolean.TRUE.equals(q.getStoresInTemporaryTable()))
                // The sample questions in the home page order, any others after them by name.
                .sorted(Comparator.comparingInt(QuestionsView::position)
                        .thenComparing(QueryDefinitionDto::getDisplayName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        if (questions.isEmpty()) {
            add(new Paragraph("No questions yet. An admin can create them under Admin › Query definitions."));
            return;
        }

        Map<String, List<QueryDefinitionDto>> byCategory = questions.stream()
                .collect(Collectors.groupingBy(
                        q -> q.getCategoryName() == null ? NO_CATEGORY : q.getCategoryName(),
                        TreeMap::new, Collectors.toList()));

        byCategory.forEach((category, list) -> {
            H2 heading = new H2(category);
            heading.addClassName("section-title");
            Div cards = new Div();
            cards.addClassName("card-grid");
            list.forEach(q -> cards.add(questionCard(q)));
            add(heading, cards);
        });
    }

    private static int position(QueryDefinitionDto query) {
        int i = Insights.QUESTION_ORDER.indexOf(query.getKey());
        return i < 0 ? Integer.MAX_VALUE : i;
    }

    static Anchor questionCard(QueryDefinitionDto query) {
        Span title = new Span(query.getDisplayName());
        title.addClassName("card-title");
        Span description = new Span(query.getDescription() == null ? "" : query.getDescription());
        description.addClassName("card-text");
        Anchor card = new Anchor(Insights.reportRoute(query.getKey()));
        card.addClassNames("card", "card-link");
        card.add(title, description);
        return card;
    }
}
