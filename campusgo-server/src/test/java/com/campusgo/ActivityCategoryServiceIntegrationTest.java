package com.campusgo;

import com.campusgo.entity.ActivityCategory;
import com.campusgo.service.ActivityCategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000"
})
class ActivityCategoryServiceIntegrationTest {

    @Autowired
    private ActivityCategoryService activityCategoryService;

    @Test
    void getEnabledCategoriesReturnsEnabledCategoriesOrderedBySortOrderAndId() {
        List<ActivityCategory> categories = activityCategoryService.getEnabledCategories();

        assertThat(categories).isNotEmpty();
        assertThat(categories).allMatch(category -> Integer.valueOf(1).equals(category.getStatus()));

        for (int i = 1; i < categories.size(); i++) {
            ActivityCategory previous = categories.get(i - 1);
            ActivityCategory current = categories.get(i);

            assertThat(current.getSortOrder()).isGreaterThanOrEqualTo(previous.getSortOrder());
            if (current.getSortOrder().equals(previous.getSortOrder())) {
                assertThat(current.getId()).isGreaterThanOrEqualTo(previous.getId());
            }
        }
    }
}
