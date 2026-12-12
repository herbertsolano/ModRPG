package com.mimod.storage;

import net.minecraft.item.ItemStack;

import java.util.List;

/** Almacén de la red que no es un inventario normal (cajones): la red lo consulta y lo usa antes que los cofres. */
public interface BulkStorage {
    /** Añade a {@code into} lo que guarda (un Entry por tipo). */
    void addContents(List<StorageNetwork.Entry> into);

    /** Saca hasta {@code amount} objetos iguales a {@code prototype}. */
    ItemStack extract(ItemStack prototype, int amount);

    /** Guarda lo que pueda de {@code stack} (solo si ya es su tipo). Devuelve lo que no cupo. */
    ItemStack insert(ItemStack stack);

    /** ¿Aceptaría al menos uno de {@code stack}? */
    boolean accepts(ItemStack stack);
}
