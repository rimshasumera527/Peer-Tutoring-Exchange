package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.controller.TutoringOfferController;
import edu.sst.peertutoringexchange.controller.TutorProfileController;
import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class Lab02ContractVerificationTest {

    @Test
    void verifyRequiredClassMappingsAndMethodSignatures() {
        assertThat(TutorProfileController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/profiles");
        assertThat(TutoringOfferController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/listings");

        assertThat(methodNames(TutorProfileController.class))
                .contains("create", "findAll", "findById", "replace", "patch", "searchByTag");
        assertThat(methodNames(TutoringOfferController.class))
                .contains("create", "findAll", "findById", "replace", "patch", "searchByTag", "findByOwnerId");

        assertThat(methodNames(TutorProfileService.class))
                .contains("create", "findAll", "findById", "replace", "patch", "searchByTag");
        assertThat(methodNames(TutoringOfferService.class))
                .contains("create", "findAll", "findById", "replace", "patch", "searchByTag", "findByOwnerId");

        assertThat(JpaRepository.class.isAssignableFrom(TutorProfileRepository.class)).isTrue();
        assertThat(JpaRepository.class.isAssignableFrom(TutoringOfferRepository.class)).isTrue();
        assertThat(methodNames(TutorProfileRepository.class))
                .contains("findByEmailIgnoreCase", "findDistinctByTag");
        assertThat(methodNames(TutoringOfferRepository.class))
                .contains("findDistinctByTag", "findByOwner_Id");
    }

    @Test
    void verifyServiceReturnTypesAndNoEntityLeaksInControllers() {
        assertSingleReturnType(TutorProfileService.class, "create", TutorProfileResponse.class);
        assertListReturnType(TutorProfileService.class, "findAll", TutorProfileResponse.class);
        assertSingleReturnType(TutorProfileService.class, "findById", TutorProfileResponse.class);
        assertSingleReturnType(TutorProfileService.class, "replace", TutorProfileResponse.class);
        assertSingleReturnType(TutorProfileService.class, "patch", TutorProfileResponse.class);
        assertListReturnType(TutorProfileService.class, "searchByTag", TutorProfileResponse.class);

        assertSingleReturnType(TutoringOfferService.class, "create", TutoringOfferResponse.class);
        assertListReturnType(TutoringOfferService.class, "findAll", TutoringOfferResponse.class);
        assertSingleReturnType(TutoringOfferService.class, "findById", TutoringOfferResponse.class);
        assertSingleReturnType(TutoringOfferService.class, "replace", TutoringOfferResponse.class);
        assertSingleReturnType(TutoringOfferService.class, "patch", TutoringOfferResponse.class);
        assertListReturnType(TutoringOfferService.class, "searchByTag", TutoringOfferResponse.class);
        assertListReturnType(TutoringOfferService.class, "findByOwnerId", TutoringOfferResponse.class);

        assertNoEntityInSignature(TutorProfileController.class);
        assertNoEntityInSignature(TutoringOfferController.class);

        // Verify all 8 required DTO classes exist in .dto package
        assertThat(List.of(
                TutorProfileCreateRequest.class, TutorProfileReplaceRequest.class, TutorProfilePatchRequest.class, TutorProfileResponse.class,
                TutoringOfferCreateRequest.class, TutoringOfferReplaceRequest.class, TutoringOfferPatchRequest.class, TutoringOfferResponse.class
        )).allMatch(c -> c.getPackageName().equals("edu.sst.peertutoringexchange.dto"));
    }

    private Set<String> methodNames(Class<?> type) {
        return Stream.of(type.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());
    }

    private Method findMethod(Class<?> type, String name) {
        return Stream.of(type.getDeclaredMethods())
                .filter(m -> m.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing method " + name + " on " + type.getSimpleName()));
    }

    private void assertSingleReturnType(Class<?> type, String name, Class<?> expected) {
        assertThat(findMethod(type, name).getReturnType()).isEqualTo(expected);
    }

    private void assertListReturnType(Class<?> type, String name, Class<?> elementType) {
        Method method = findMethod(type, name);
        assertThat(method.getReturnType()).isEqualTo(List.class);
        Type genericReturn = method.getGenericReturnType();
        assertThat(genericReturn).isInstanceOf(ParameterizedType.class);
        Type actualArg = ((ParameterizedType) genericReturn).getActualTypeArguments()[0];
        assertThat(actualArg).isEqualTo(elementType);
    }

    private void assertNoEntityInSignature(Class<?> controllerClass) {
        for (Method m : controllerClass.getDeclaredMethods()) {
            assertThat(m.getReturnType().getName()).doesNotContain(".entity.");
            assertThat(m.getGenericReturnType().getTypeName()).doesNotContain(".entity.");
            for (Class<?> param : m.getParameterTypes()) {
                assertThat(param.getName()).doesNotContain(".entity.");
            }
        }
        assertThat(TutorProfile.class.getPackageName()).isEqualTo("edu.sst.peertutoringexchange.entity");
        assertThat(TutoringOffer.class.getPackageName()).isEqualTo("edu.sst.peertutoringexchange.entity");
    }
}
