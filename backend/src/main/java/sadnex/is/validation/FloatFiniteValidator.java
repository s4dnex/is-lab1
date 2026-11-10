package sadnex.is.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class FloatFiniteValidator implements ConstraintValidator<Finite, Float> {
    @Override
    public boolean isValid(Float value, ConstraintValidatorContext context) {
        return value == null || Float.isFinite(value);
    }
}