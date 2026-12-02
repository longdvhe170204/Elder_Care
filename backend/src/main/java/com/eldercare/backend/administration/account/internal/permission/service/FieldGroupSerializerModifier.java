package com.eldercare.backend.administration.account.internal.permission.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldGroup;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.SelfHiddenFields;
import com.eldercare.backend.administration.account.api.VisibilityTarget;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.dto.Visibility;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.ValueSerializerModifier;

/**
 * Giới hạn trường khi tuần tự hóa (002 T023; research A-08; FR-022): thuộc tính mang {@link FieldGroup} chỉ được ghi
 * khi người dùng hiện tại xem đầy đủ nhóm đó trên đối tượng của DTO ({@link VisibilityTarget}); thuộc tính
 * {@code hiddenFields} của DTO được ghi lại bằng danh sách tên trường đã bỏ. Mức "chỉ có/không" cũng bỏ trường: DTO tự
 * mang cờ có/không (ví dụ {@code coNguyenVong} của 001). Không xác định được người dùng thì bỏ mọi trường có nhóm.
 * DTO cài {@link SelfHiddenFields} thì các trường nó tự khai cũng bị bỏ và ghi vào {@code hiddenFields} ("Đổi api"
 * 2026-10-24, 001 FR-023m).
 */
public class FieldGroupSerializerModifier extends ValueSerializerModifier {

    public static final String HIDDEN_FIELDS = "hiddenFields";

    // Kết quả kiểm theo (đối tượng, nhóm) trong một lần ghi JSON: mỗi trường và hiddenFields không kiểm lại (đo
    // 2026-12-02)
    private static final Object CHECKED = FieldGroupSerializerModifier.class.getName() + ".checked";

    private final ObjectProvider<CurrentUser> currentUser;
    private final ObjectProvider<FieldVisibilityApi> visibility;

    public FieldGroupSerializerModifier(
            ObjectProvider<CurrentUser> currentUser, ObjectProvider<FieldVisibilityApi> visibility) {
        this.currentUser = currentUser;
        this.visibility = visibility;
    }

    @Override
    public List<BeanPropertyWriter> changeProperties(
            SerializationConfig config, BeanDescription.Supplier beanDesc, List<BeanPropertyWriter> properties) {
        Map<String, InfoGroup> grouped = new LinkedHashMap<>();
        for (BeanPropertyWriter property : properties) {
            FieldGroup group = property.getAnnotation(FieldGroup.class);
            if (group != null) {
                grouped.put(property.getName(), group.value());
            }
        }
        boolean selfHiding = SelfHiddenFields.class.isAssignableFrom(beanDesc.getBeanClass());
        if (grouped.isEmpty() && !selfHiding) {
            return properties;
        }
        List<String> names = properties.stream()
                .map(BeanPropertyWriter::getName)
                .filter(name -> !name.equals(HIDDEN_FIELDS))
                .toList();
        List<BeanPropertyWriter> result = new ArrayList<>(properties.size());
        for (BeanPropertyWriter property : properties) {
            if (property.getName().equals(HIDDEN_FIELDS)) {
                result.add(new HiddenFieldsWriter(property, names, grouped));
            } else if (grouped.containsKey(property.getName()) || selfHiding) {
                result.add(new GroupedWriter(property, grouped.get(property.getName())));
            } else {
                result.add(property);
            }
        }
        return result;
    }

    /** Trường bị ẩn với người xem: theo nhóm thông tin, hoặc do DTO tự khai ({@link SelfHiddenFields}). */
    private boolean hidden(Object bean, String name, InfoGroup group, SerializationContext ctxt) {
        if (bean instanceof SelfHiddenFields s && s.selfHiddenFields().contains(name)) {
            return true;
        }
        return group != null && !visible(bean, group, ctxt);
    }

    @SuppressWarnings("unchecked")
    private boolean visible(Object bean, InfoGroup group, SerializationContext ctxt) {
        Target target = bean instanceof VisibilityTarget t ? t.visibilityTarget() : Target.UNSPECIFIED;
        var checked = (Map<List<Object>, Boolean>) ctxt.getAttribute(CHECKED);
        if (checked == null) {
            checked = new HashMap<>();
            ctxt.setAttribute(CHECKED, checked);
        }
        return checked.computeIfAbsent(List.of(target, group), key -> check(target, group));
    }

    private boolean check(Target target, InfoGroup group) {
        try {
            return visibility.getObject().canView(currentUser.getObject(), group, target) == Visibility.FULL;
        } catch (IllegalStateException noCurrentUser) {
            return false;
        }
    }

    /** Thuộc tính có nhóm (hoặc của DTO tự ẩn trường): chỉ ghi khi người xem được thấy; {@code group} rỗng là không nhóm. */
    private final class GroupedWriter extends BeanPropertyWriter {

        private final InfoGroup group;

        GroupedWriter(BeanPropertyWriter base, InfoGroup group) {
            super(base);
            this.group = group;
        }

        @Override
        public void serializeAsProperty(Object bean, JsonGenerator gen, SerializationContext ctxt) throws Exception {
            if (!hidden(bean, getName(), group, ctxt)) {
                super.serializeAsProperty(bean, gen, ctxt);
            }
        }
    }

    /** {@code hiddenFields}: tên các thuộc tính đã bỏ, theo thứ tự khai báo. */
    private final class HiddenFieldsWriter extends BeanPropertyWriter {

        private final List<String> names;
        private final Map<String, InfoGroup> grouped;

        HiddenFieldsWriter(BeanPropertyWriter base, List<String> names, Map<String, InfoGroup> grouped) {
            super(base);
            this.names = names;
            this.grouped = grouped;
        }

        @Override
        public void serializeAsProperty(Object bean, JsonGenerator gen, SerializationContext ctxt) {
            gen.writeName(getName());
            gen.writeStartArray();
            for (String name : names) {
                if (hidden(bean, name, grouped.get(name), ctxt)) {
                    gen.writeString(name);
                }
            }
            gen.writeEndArray();
        }
    }
}
