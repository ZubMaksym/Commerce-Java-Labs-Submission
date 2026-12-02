package market.cosmocats.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class CosmicWordValidator implements ConstraintValidator<CosmicWordCheck, String> {
    private static final Pattern TERM = Pattern.compile("star|galaxy|comet", Pattern.CASE_INSENSITIVE);

    @Override
    public boolean isValid(String name, ConstraintValidatorContext context) {
        return name == null || TERM.matcher(name).find();
    }
}
