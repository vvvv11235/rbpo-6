package com.example.bakery.service;

import com.example.bakery.model.BakingRequest;
import com.example.bakery.model.Recipe;
import com.example.bakery.model.User;
import com.example.bakery.repository.BakingRequestRepository;
import com.example.bakery.repository.RecipeRepository;
import com.example.bakery.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BakingRequestService {

    private final BakingRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final RecipeRepository recipeRepository;

    public BakingRequestService(BakingRequestRepository requestRepository,
                                UserRepository userRepository,
                                RecipeRepository recipeRepository) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.recipeRepository = recipeRepository;
    }

    public List<BakingRequest> findAll() {
        return requestRepository.findAll();
    }

    // Бизнес-операция 3: Создание заявки
    @Transactional
    public BakingRequest create(BakingRequest request) {
        // Перезагружаем связанные сущности из БД по id, чтобы не доверять телу запроса
        if (request.getUser() == null || request.getUser().getId() == null) {
            throw new IllegalArgumentException("Не указан пользователь заявки");
        }
        if (request.getRecipe() == null || request.getRecipe().getId() == null) {
            throw new IllegalArgumentException("Не указан рецепт заявки");
        }

        User user = userRepository.findById(request.getUser().getId())
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
        Recipe recipe = recipeRepository.findById(request.getRecipe().getId())
                .orElseThrow(() -> new IllegalArgumentException("Рецепт не найден"));

        BakingRequest entity = new BakingRequest();
        entity.setUser(user);
        entity.setRecipe(recipe);
        entity.setQuantity(request.getQuantity());
        entity.setCreatedAt(LocalDateTime.now()); // Время ставит сервер
        entity.setStatus("PENDING");
        return requestRepository.save(entity);
    }

    // Бизнес-операция 5: Отмена заявки
    @Transactional
    public BakingRequest cancel(Long id) {
        BakingRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заявка не найдена"));

        if (!request.getStatus().equals("PENDING")) {
            throw new IllegalArgumentException("Можно отменить только заявку в статусе PENDING");
        }

        request.setStatus("CANCELLED");
        return requestRepository.save(request);
    }

     //Проверка «владелец заявки».
     //Используется в @PreAuthorize на BusinessController.cancelRequest.
    public boolean isOwner(Long requestId, String username) {
        return requestRepository.findById(requestId)
                .map(r -> r.getUser() != null
                        && r.getUser().getUsername() != null
                        && r.getUser().getUsername().equals(username))
                .orElse(false);
    }
}