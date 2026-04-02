package com.codingshuttle.projects.lovable_clone.mapper;

import com.codingshuttle.projects.lovable_clone.dto.subscription.PlanResponse;
import com.codingshuttle.projects.lovable_clone.dto.subscription.SubscriptionResponse;
import com.codingshuttle.projects.lovable_clone.entity.Plan;
import com.stripe.model.Subscription;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SubscriptionMapper {
//    SubscriptionResponse toSubscriptionResponse(Subscription subscription);
    SubscriptionResponse toSubscriptionResponse(com.codingshuttle.projects.lovable_clone.entity.Subscription subscription);

    PlanResponse toPlanResponse(Plan plan);
}
