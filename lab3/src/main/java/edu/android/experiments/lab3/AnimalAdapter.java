package edu.android.experiments.lab3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

final class AnimalAdapter extends RecyclerView.Adapter<AnimalAdapter.AnimalViewHolder> {
    interface OnAnimalClick {
        void onClick(Animal animal);
    }

    private final List<Animal> animals;
    private final OnAnimalClick listener;

    AnimalAdapter(List<Animal> animals, OnAnimalClick listener) {
        this.animals = animals;
        this.listener = listener;
        setHasStableIds(true);
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull
    @Override
    public AnimalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_animal, parent, false);
        return new AnimalViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AnimalViewHolder holder, int position) {
        Animal animal = animals.get(position);
        holder.name.setText(animal.name);
        holder.image.setImageResource(animal.image);
        holder.itemView.setActivated(false);
        holder.itemView.setContentDescription(animal.name);
    }

    @Override
    public long getItemId(int position) {
        return animals.get(position).id;
    }

    @Override
    public int getItemCount() {
        return animals.size();
    }

    void append(Animal animal) {
        int index = animals.size();
        animals.add(animal);
        notifyItemInserted(index);
    }

    final class AnimalViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final ImageView image;

        AnimalViewHolder(View view) {
            super(view);
            name = view.findViewById(R.id.animal_name);
            image = view.findViewById(R.id.animal_image);
            view.setOnClickListener(clicked -> {
                // Read the position at click time, never capture an old bind position.
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) listener.onClick(animals.get(position));
            });
        }
    }
}
