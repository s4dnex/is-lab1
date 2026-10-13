package sadnex.is.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

final class FiniteValidator {
    private FiniteValidator() {
    }

    static class ForFloat implements ConstraintValidator<Finite, Float> {

        @Override
        public boolean isValid(Float value, ConstraintValidatorContext context) {
            return value == null || Float.isFinite(value);
        }
    }

    static class ForDouble implements ConstraintValidator<Finite, Double> {

        @Override
        public boolean isValid(Double value, ConstraintValidatorContext context) {
            return value == null || Double.isFinite(value);
        }
    }
}
