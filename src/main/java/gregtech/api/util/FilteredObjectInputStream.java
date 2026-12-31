package gregtech.api.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;
import java.util.HashSet;
import java.util.Set;

/**
 * An {@link ObjectInputStream} for old save data that only reads the classes the data is known to contain. The list
 * needs every class the stream describes, which includes serializable superclasses and array types.
 */
public class FilteredObjectInputStream extends ObjectInputStream {

    private final Set<String> allowedClasses = new HashSet<>();

    public FilteredObjectInputStream(InputStream in, Class<?>... allowedClasses) throws IOException {
        super(in);
        for (Class<?> allowedClass : allowedClasses) {
            this.allowedClasses.add(allowedClass.getName());
        }
    }

    protected void checkAllowed(String className) throws InvalidClassException {
        if (!allowedClasses.contains(className)) {
            throw new InvalidClassException(className, "Class is not part of this save data");
        }
    }

    @Override
    protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
        checkAllowed(desc.getName());
        return super.resolveClass(desc);
    }

    @Override
    protected Class<?> resolveProxyClass(String[] interfaces) throws IOException {
        throw new InvalidClassException("Proxy classes are not part of this save data");
    }
}
